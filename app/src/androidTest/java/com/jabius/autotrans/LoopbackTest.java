package com.jabius.autotrans;

import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercise Android network security config with a real ephemeral loopback socket. */
public class LoopbackTest {
    // Optional integration check against a user-started LibreTranslate-compatible
    // service on a forwarded loopback port. Only the fixed public example is sent.
    @Test public void japaneseServer() throws Exception {
        String port=androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("pcPort");
        org.junit.Assume.assumeTrue(port!=null && port.matches("[0-9]{1,5}"));
        try (ServerTranslator translator=new ServerTranslator(ServerTranslator.Protocol.LIBRE,
                "http://127.0.0.1:"+port+"/translate","","")) {
            String result=translator.translate("ja","ko","この動画を最後まで見てくれてありがとうございます。");
            assertTrue(result,result.matches(".*[가-힣].*"));
        }
    }

    @Test public void localModelProtocol() throws Exception {
        try(ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));
            ServerTranslator provider=new ServerTranslator(ServerTranslator.Protocol.OLLAMA,
                    "http://127.0.0.1:"+server.getLocalPort()+"/api/chat","local-test","")) {
            server.setSoTimeout(5000);
            FutureTask<String> task=new FutureTask<>(()->{
                try(Socket socket=server.accept()) {
                    socket.setSoTimeout(5000);
                    BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.US_ASCII));
                    assertTrue(in.readLine().startsWith("POST /api/chat "));
                    int length=0;
                    for (String line;(line=in.readLine())!=null && !line.isEmpty();) {
                        if (line.startsWith("Content-Length:")) length=Integer.parseInt(line.substring(15).trim());
                    }
                    char[] data=new char[length];
                    for (int count=0;count<length;) {
                        int read=in.read(data,count,length-count);
                        if (read==-1) throw new EOFException();
                        count+=read;
                    }
                    String json="{\"message\":{\"content\":\"안녕하세요\"}}";
                    byte[] body=json.getBytes(StandardCharsets.UTF_8);
                    OutputStream stream=socket.getOutputStream();
                    stream.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "+
                            body.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                    stream.write(body);
                    stream.flush();
                    return new String(data);
                }
            });
            new Thread(task).start();
            assertEquals("안녕하세요",provider.translate("en","ko","Hello"));
            assertTrue(task.get(6,TimeUnit.SECONDS).contains("Hello"));
        }
    }
}
