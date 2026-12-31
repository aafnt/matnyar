package ir.matnyar.app.core;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public final class Fetcher {
    public static Document get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Matnyar/1.0");
        c.setRequestProperty("Accept-Language", "fa,ar;q=0.8");
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("پاسخ سایت: " + code);
            try (InputStream in = c.getInputStream()) {
                return Jsoup.parse(in, null, c.getURL().toString());
            }
        } finally {
            c.disconnect();
        }
    }
}
