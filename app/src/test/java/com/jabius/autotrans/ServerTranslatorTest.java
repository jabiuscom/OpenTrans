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
}
