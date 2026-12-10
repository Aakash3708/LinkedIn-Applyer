package com.personal.linkedinapplyer;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
public class ShareProtocolTest {
    private static int count;
    static void check(boolean b) { if(!b) throw new AssertionError("Check " + (count+1)); count++; }
    static void rejects(Runnable r){try{r.run();throw new AssertionError("Accepted invalid input");}catch(IllegalArgumentException expected){count++;}}
    public static void main(String[] args) throws Exception {
        String shortLink="https://lnkd.in/p/EXAMPLE8";
        String longLink="https://www.linkedin.com/posts/sample-author_sample-job-share-1234567890123456789-ABcd";
        String endpoint="https://script.google.com/macros/s/AKfycbEXAMPLE123456/exec";
        String key="a".repeat(64);
        check(ShareProtocol.link("See this job: "+shortLink).equals(shortLink));
        check(ShareProtocol.link(longLink+"?utm_source=whatsapp&rcm=123").equals(longLink));
        check(ShareProtocol.link("https://www.linkedin.com/jobs/search/?currentJobId=123456789&tracking=1").equals("https://www.linkedin.com/jobs/search/?currentJobId=123456789"));
        check(ShareProtocol.link("https://www.linkedin.com/feed/update/urn:li:activity:123456789/").contains("urn:li:activity:"));
        rejects(()->ShareProtocol.link("https://linkedin.com.evil.example/posts/test"));
        rejects(()->ShareProtocol.link("https://evil.example@linkedin.com/posts/test"));
        rejects(()->ShareProtocol.link(shortLink+" "+longLink));
        rejects(()->ShareProtocol.link("plain text"));
        rejects(()->ShareProtocol.deployment("https://script.google.com.evil.example/macros/s/AKfycbEXAMPLE123456/exec"));
        rejects(()->ShareProtocol.deployment(endpoint+"?foo=bar"));
        check(ShareProtocol.randomHex(32).matches("[a-f0-9]{64}"));
        check(!ShareProtocol.randomHex(32).equals(ShareProtocol.randomHex(32)));
        String url=ShareProtocol.request(endpoint,key,shortLink);
        check(!url.contains(key));
        Map<String,String> q=new HashMap<>();for(String param:URI.create(url).getRawQuery().split("&")){String[] p=param.split("=",2);q.put(p[0],URLDecoder.decode(p[1],StandardCharsets.UTF_8));}
        check(q.get("link").equals(shortLink));
        check(q.get("sig").equals(ShareProtocol.signature(key,q.get("ts"),q.get("nonce"),shortLink)));
        System.out.println(count+" Java protocol checks passed.");
        System.out.println("Cross-language test vector: "+ShareProtocol.signature(key,"1796150400000","0123456789abcdef0123456789abcdef",shortLink));
    }
}
