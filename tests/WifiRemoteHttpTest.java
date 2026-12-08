package pt.padel.marcador;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

public final class WifiRemoteHttpTest {
    private static final String WATCH = "00112233445566778899aabbccddeeff";
    private static final String TABLET = "ffeeddccbbaa99887766554433221100";
    private static final String WATCH_AUTH = "Authorization: Bearer " + WATCH + "\r\n";
    private static final String[] TOKENS = {WATCH, TABLET, "", ""};
    private static int points;

    private static String request(String method, String path, String headers, String[] tokens) throws Exception {
        return request(method, path, headers, "", tokens);
    }

    private static String request(String method, String path, String headers, String body, String[] tokens) throws Exception {
        String wire = method + " " + path + " HTTP/1.1\r\nHost: scoreboard\r\n" + headers + "\r\n" + body;
        ByteArrayOutputStream response = new ByteArrayOutputStream();
        WifiRemoteHttp.serve(new ByteArrayInputStream(wire.getBytes(StandardCharsets.US_ASCII)),
                response, tokens, (slot, token, action) -> {
                    if ("ponto".equals(action)) points++;
                    return "Test team " + points;
                });
        return response.toString("UTF-8");
    }

    private static void expect(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private static void rejected(String response) {
        expect(response.startsWith("HTTP/1.1 404 "), "protected routes must reject missing or invalid pairing");
        expect(!response.contains("Test team"), "an unauthorized request must not disclose names or score");
    }

    public static void main(String[] args) throws Exception {
        rejected(request("GET", "/resultado", "", TOKENS));
        rejected(request("GET", "/c/1/resultado", "", TOKENS));
        rejected(request("POST", "/c/1/ponto", "", TOKENS));
        rejected(request("POST", "/c/2/ponto", WATCH_AUTH, TOKENS));
        rejected(request("GET", "/c/1/resultado?token=" + WATCH, "", TOKENS));
        rejected(request("GET", "/c/1/resultado", WATCH_AUTH + WATCH_AUTH, TOKENS));
        rejected(request("GET", "/c/1/resultado", WATCH_AUTH, new String[4]));
        expect(points == 0, "unauthorized commands must not call the scoreboard");
        String page = request("GET", "/remote/1", "", TOKENS);
        expect(page.startsWith("HTTP/1.1 200 ") && page.contains("location.hash"), "the browser page must accept a fragment");
        expect(!page.contains(WATCH) && !page.contains("Test team"), "the browser page must not embed private data");
        expect(page.contains("Cache-Control: no-store") && page.contains("Referrer-Policy: no-referrer"),
                "the browser page must avoid storing responses or sending a referrer");
        String prefetch = request("GET", "/c/1/ponto", WATCH_AUTH, TOKENS);
        expect(prefetch.startsWith("HTTP/1.1 405 ") && points == 0, "opening a link must never score");
        expect(request("GET", "/c/1/score", WATCH_AUTH, TOKENS).endsWith("Test team 0\n"),
                "an authorized remote must be able to read the score");
        String jsonHeader = WATCH_AUTH + "Content-Type: application/json\r\nContent-Length: 2\r\n";
        expect(request("POST", "/c/1/ponto", jsonHeader, "{", TOKENS).startsWith("HTTP/1.1 400 ") && points == 0,
                "an incomplete POST body must not score");
        expect(request("POST", "/c/1/point", jsonHeader, "{}", TOKENS).endsWith("Test team 1\n") && points == 1,
                "an authenticated POST with a Shortcuts JSON body must score once");
        rejected(request("POST", "/c/1/ponto", WATCH_AUTH, new String[] {TABLET, "", "", ""}));
        expect(points == 1, "rotating a credential must block the previous holder");
        System.out.println("Wi-Fi HTTP authorization, safe methods and browser endpoint passed.");
    }
}
