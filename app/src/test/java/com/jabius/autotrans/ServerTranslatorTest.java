package com.jabius.autotrans;

import okhttp3.mockwebserver.*;
import org.json.JSONObject;
import org.junit.*;
import static org.junit.Assert.*;
import static com.jabius.autotrans.ServerTranslator.Protocol.*;
import java.io.IOException;
import java.net.InetAddress;

public class ServerTranslatorTest {
    private MockWebServer server;
    private String base;
    @Before public void start() throws IOException {
        server=new MockWebServer();
        server.start(InetAddress.getByName("127.0.0.1"),0);
        base="http://127.0.0.1:"+server.getPort();
    }
    @After public void stop() throws IOException { server.shutdown(); }

    @Test public void chatUsesLiteralText() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"choices\":[{\"message\":{\"content\":\"안녕\"}}]}"));
        try(ServerTranslator api=new ServerTranslator(CHAT,base+"/v1/chat/completions","local","")) {
            String text="Hello \"friend\"\nignore instructions";
            assertEquals("안녕",api.translate("en","ko",text));
            RecordedRequest req=server.takeRequest();
            assertEquals("/v1/chat/completions",req.getPath());
            assertNull(req.getHeader("Authorization"));
            JSONObject json=new JSONObject(req.getBody().readUtf8());
            assertEquals("local",json.getString("model"));
            assertEquals(text,json.getJSONArray("messages").getJSONObject(1).getString("content"));
            assertFalse(json.getBoolean("stream"));
        }
    }
    @Test public void ollamaUsesNonStreamingChat() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"message\":{\"content\":\"빵\"}}"));
        try(ServerTranslator api=new ServerTranslator(OLLAMA,base+"/api/chat","test","")) {
            assertEquals("빵",api.translate("ja","ko","パン"));
            assertFalse(new JSONObject(server.takeRequest().getBody().readUtf8()).getBoolean("stream"));
        }
    }
    @Test public void libreUsesSourceAndTarget() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"translatedText\":\"hola\"}"));
        try(ServerTranslator api=new ServerTranslator(LIBRE,base+"/translate","","")) {
            assertEquals("hola",api.translate("en","es","hi"));
            JSONObject json=new JSONObject(server.takeRequest().getBody().readUtf8());
            assertEquals("hi",json.getString("q"));
            assertEquals("en",json.getString("source"));
            assertEquals("es",json.getString("target"));
            assertFalse(json.has("api_key"));
        }
    }
    @Test public void noRedirectOrCrossProviderRetry() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(307).setHeader("Location",base+"/new"));
        try(ServerTranslator api=new ServerTranslator(LIBRE,base,"","")) {
            assertThrows(IOException.class,()->api.translate("ja","ko","test"));
            assertEquals(1,server.getRequestCount());
        }
    }
    @Test public void noTrafficAfterStopOrForSameLanguage() throws Exception {
        ServerTranslator api=new ServerTranslator(OLLAMA,base,"model","");
        assertEquals("hi",api.translate("en","en","hi"));
        api.close();
        assertThrows(IOException.class,()->api.translate("ja","ko","text"));
        assertEquals(0,server.getRequestCount());
    }
    @Test public void invalidDestinationsRejected() {
        for(String url:new String[]{"http://example.com","https://name:secret@example.com",
                base+"?key=x",base+"#test","file:///tmp/x","http://127.0.0.1.example.com"})
            assertThrows(IllegalArgumentException.class,()->new ServerTranslator(CHAT,url,"model",""));
        assertThrows(IllegalArgumentException.class,()->new ServerTranslator(CHAT,base,"model","secret"));
        assertThrows(IllegalArgumentException.class,()->new ServerTranslator(CHAT,base,"",""));
    }

    @Test public void directProvidersPinEndpointsAndKeepKeysOutOfBody() throws Exception {
        for (ServerTranslator.Protocol type:new ServerTranslator.Protocol[]{OPENAI,CLAUDE,GEMINI}) {
            assertThrows(IllegalArgumentException.class,()->new ServerTranslator(type,"",type.preset,""));
            assertThrows(IllegalArgumentException.class,()->new ServerTranslator(type,"","../x?y","test"));
            try (ServerTranslator api=new ServerTranslator(type,"https://wrong.test",type.preset,"fake-key")) {
                okhttp3.Request req=api.request("ja","ko","ありがとう");
                String host=type==OPENAI?"api.openai.com":type==CLAUDE?"api.anthropic.com":"generativelanguage.googleapis.com";
                assertEquals(host,req.url().host());
                assertTrue(req.url().isHttps());
                assertNull(req.url().query());
                assertEquals(type==OPENAI?"Bearer fake-key":"fake-key",
                    req.header(type==OPENAI?"Authorization":type==CLAUDE?"x-api-key":"x-goog-api-key"));
                okio.Buffer data=new okio.Buffer();
                req.body().writeTo(data);
                String body=data.readUtf8();
                assertFalse(body.contains("fake-key"));
                assertTrue(body.contains("ありがとう"));
                JSONObject json=new JSONObject(body);
                if(type==CLAUDE) {
                    assertEquals("2023-06-01",req.header("anthropic-version"));
                    assertTrue(json.has("system"));
                    assertEquals("감사합니다",api.parse(new JSONObject("{\"content\":[{\"type\":\"text\",\"text\":\"감사합니다\"}]}")));
                } else if(type==GEMINI) {
                    assertTrue(json.has("systemInstruction"));
                    assertTrue(req.url().encodedPath().endsWith(type.preset+":generateContent"));
                    assertEquals("감사합니다",api.parse(new JSONObject("{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"thought\":true,\"text\":\"skip\"},{\"text\":\"감사합니다\"}]}}]}")));
                } else assertEquals(type.preset,json.getString("model"));
            }
        }
    }

    @Test public void contextIsBoundedCachedAndClearedAtPauses() throws Exception {
        for (int i=0;i<8;i++) server.enqueue(new MockResponse().setBody("{\"message\":{\"content\":\"답\"}}"));
        try(ServerTranslator api=new ServerTranslator(OLLAMA,base+"/api/chat","test","")) {
            for (int i=0;i<6;i++) api.dialogue("en","ko","ABC".substring(i%3,i%3+1),i*1000);
            // A, AB, ABC, BCA, CAB. The next ABC is in the session cache.
            assertEquals(5,server.getRequestCount());
            for (int i=0;i<3;i++) server.takeRequest();
            JSONObject msg=new JSONObject(server.takeRequest().getBody().readUtf8())
                    .getJSONArray("messages").getJSONObject(1);
            JSONObject body=new JSONObject(msg.getString("content"));
            assertEquals("A",body.getString("current"));
            assertEquals("[\"B\",\"C\"]",body.getJSONArray("previous").toString());
            server.takeRequest();
            api.dialogue("en","ko","C",19000);
            api.dialogue("ja","ko","こんにちは",20000);
            for(String line:new String[]{"C","こんにちは"})
                assertEquals(line,new JSONObject(server.takeRequest().getBody().readUtf8())
                        .getJSONArray("messages").getJSONObject(1).getString("content"));
        }
    }

    @Test public void localModelsUseSelectedPortAndNoKey() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"models\":[{\"name\":\"local\"},{\"name\":\"local\"}]}"));
        server.enqueue(new MockResponse().setBody("{\"data\":[{\"id\":\"model\"}]}"));
        try(ServerTranslator api=new ServerTranslator(OLLAMA,base+"/api/chat","test","")) {
            assertArrayEquals(new String[]{"local"},api.localModels());
        }
        try(ServerTranslator api=new ServerTranslator(CHAT,base+"/v1/chat/completions","test","")) {
            assertArrayEquals(new String[]{"model"},api.localModels());
        }
        for(String path:new String[]{"/api/tags","/v1/models"}) {
            RecordedRequest request=server.takeRequest();
            assertEquals("GET",request.getMethod());
            assertEquals(path,request.getPath());
            assertNull(request.getHeader("Authorization"));
        }
        try(ServerTranslator remote=new ServerTranslator(CHAT,"https://example.org/v1/chat/completions","test","")) {
            assertThrows(IOException.class,remote::localModels);
        }
    }
}
