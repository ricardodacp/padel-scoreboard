package pt.padel.marcador;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class WifiRemoteHttp {
    private static final Pattern PAGE = Pattern.compile("/remote/([1-4])");
    private static final Pattern API = Pattern.compile("/c/([1-4])/(score|point|opponent|undo|resultado|ponto|adversario|desfazer)");
    private static final Pattern TOKEN = Pattern.compile("[a-f0-9]{32}");
    private static final Pattern BEARER = Pattern.compile("(?i:Bearer) ([a-f0-9]{32})");
    private static final String NOT_FOUND = "Invalid address or access revoked.";

    interface Scoreboard {
        String send(String slot, String token, String action);
    }

    private WifiRemoteHttp() {}

    static boolean validToken(String token) {
        return token != null && TOKEN.matcher(token).matches();
    }

    static void serve(InputStream in, OutputStream out, String[] accessTokens, Scoreboard scoreboard) throws IOException {
        String[] headers = readHeaders(in);
        if (headers == null || headers.length == 0) return;

        String[] request = headers[0].split(" ", -1);
        if (request.length != 3 || !(request[2].equals("HTTP/1.1") || request[2].equals("HTTP/1.0"))) {
            respond(out, "400 Bad Request", "text/plain", "", "Invalid request.");
            return;
        }

        Matcher page = PAGE.matcher(request[1]);
        if (page.matches() && request[0].equals("GET")) {
            respond(out, "200 OK", "text/html", "", remotePage(page.group(1)));
            return;
        }

        Matcher api = API.matcher(request[1]);
        if (api.matches()) {
            String slot = api.group(1);
            String token = requestToken(headers);
            String expected = accessTokens[Integer.parseInt(slot) - 1];
            if (token != null && validToken(expected) && MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.US_ASCII), token.getBytes(StandardCharsets.US_ASCII))) {
                // Keep the saved scoring mappings and the older authenticated action URLs compatible.
                String action = switch (api.group(2)) {
                    case "score" -> "resultado";
                    case "point" -> "ponto";
                    case "opponent" -> "adversario";
                    case "undo" -> "desfazer";
                    default -> api.group(2);
                };
                String allowed = action.equals("resultado") ? "GET" : "POST";
                if (!request[0].equals(allowed)) {
                    respond(out, "405 Method Not Allowed", "text/plain", "Allow: " + allowed + "\r\n", "Invalid HTTP method.");
                    return;
                }
                if (allowed.equals("POST") && !consumePostBody(in, headers)) {
                    respond(out, "400 Bad Request", "text/plain", "", "Invalid request.");
                    return;
                }
                String result = scoreboard.send(slot, token, action);
                if (result != null) {
                    respond(out, "200 OK", "text/plain", "", result);
                    return;
                }
            }
        }
        respond(out, "404 Not Found", "text/plain", "", NOT_FOUND);
    }

    private static String[] readHeaders(InputStream in) throws IOException {
        ByteArrayOutputStream request = new ByteArrayOutputStream();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        int tail = 0;
        while (request.size() < 8192 && System.nanoTime() < deadline) {
            int value = in.read();
            if (value == -1) return null;
            tail = (tail << 8) | value;
            request.write(value);
            if (tail == 0x0d0a0d0a) return request.toString("US-ASCII").split("\r\n");
        }
        return null;
    }

    private static String requestToken(String[] headers) {
        String token = null;
        for (int i = 1; i < headers.length; i++) {
            int separator = headers[i].indexOf(':');
            if (separator <= 0 || !headers[i].substring(0, separator).trim().equalsIgnoreCase("Authorization")) continue;
            Matcher bearer = BEARER.matcher(headers[i].substring(separator + 1).trim());
            if (token != null || !bearer.matches()) return null;
            token = bearer.group(1);
        }
        return token;
    }

    // Some automation clients send an empty JSON object even when the action needs no body.
    private static boolean consumePostBody(InputStream in, String[] headers) throws IOException {
        int length = -1;
        for (int i = 1; i < headers.length; i++) {
            int separator = headers[i].indexOf(':');
            if (separator <= 0) continue;
            String name = headers[i].substring(0, separator).trim();
            if (name.equalsIgnoreCase("Transfer-Encoding")) return false;
            if (!name.equalsIgnoreCase("Content-Length")) continue;
            String value = headers[i].substring(separator + 1).trim();
            if (length != -1 || !value.matches("[0-9]{1,4}")) return false;
            length = Integer.parseInt(value);
            if (length > 4096) return false;
        }
        if (length <= 0) return true;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        for (int i = 0; i < length; i++) {
            if (System.nanoTime() >= deadline || in.read() == -1) return false;
        }
        return true;
    }

    private static void respond(OutputStream out, String status, String type, String extraHeaders, String body) throws IOException {
        byte[] bytes = (body + "\n").getBytes(StandardCharsets.UTF_8);
        out.write(("HTTP/1.1 " + status + "\r\n"
                + "Content-Type: " + type + "; charset=utf-8\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Cache-Control: no-store\r\nReferrer-Policy: no-referrer\r\n"
                + "X-Content-Type-Options: nosniff\r\n"
                + "Content-Security-Policy: default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; "
                + "connect-src 'self'; frame-ancestors 'none'; base-uri 'none'\r\n"
                + extraHeaders + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);
        out.flush();
    }

    private static String remotePage(String slot) {
        return "<!doctype html><html lang=en><head><meta charset=utf-8>"
                + "<meta name=viewport content='width=device-width,initial-scale=1'><title>Padel</title><style>"
                + "body{margin:0;min-height:100vh;box-sizing:border-box;padding:14px;display:grid;gap:12px;"
                + "grid-template-rows:auto 1fr 1fr auto;background:#0a2266;color:#fff;font:600 17px system-ui,sans-serif}"
                + "button{border:0;border-radius:20px;font:800 clamp(22px,7vw,40px) system-ui,sans-serif;touch-action:manipulation}"
                + "button:active{transform:translateY(4px)}"
                + "#a{background:#e2f43c;color:#0a2266;box-shadow:0 6px 0 #93a313}"
                + "#b{background:#fff;color:#0a2266;box-shadow:0 6px 0 #93a313}"
                + "#u{min-height:64px;background:#1d43a6;color:#fff;box-shadow:0 6px 0 #081c55;font-size:22px}"
                + "pre{margin:0;white-space:pre-wrap;text-align:center;font:700 17px system-ui,sans-serif}</style></head><body>"
                + "<pre id=res>Open the private link shown on the scoreboard.</pre>"
                + "<button id=a hidden>Team point</button>"
                + "<button id=b hidden>Opponent point</button>"
                + "<button id=u hidden>Undo</button>"
                + "<script>const score=document.getElementById('res'),token=location.hash.slice(1);"
                + "const controls=[['a','point'],['b','opponent'],['u','undo']];"
                + "const pt=/^pt(?:-|$)/i.test(navigator.language||'');"
                + "const revoked=pt?'Acesso inválido. Abre o novo endereço mostrado no marcador.':"
                + "'Access revoked. Open the new link shown on the scoreboard.';"
                + "const disconnected=pt?'Sem ligação ao marcador':'Cannot reach the scoreboard';"
                + "if(pt){document.documentElement.lang='pt';score.textContent='Abre o endereço privado mostrado no marcador.';"
                + "document.getElementById('a').textContent='Ponto da equipa';"
                + "document.getElementById('b').textContent='Ponto do adversário';"
                + "document.getElementById('u').textContent='Desfazer';}"
                + "let timer;"
                + "async function send(action,method){try{"
                + "const response=await fetch('/c/" + slot + "/'+action,{method:method,headers:{Authorization:'Bearer '+token}});"
                + "if(response.status===404){clearInterval(timer);"
                + "controls.forEach(([id])=>document.getElementById(id).hidden=true);"
                + "score.textContent=revoked;return;}"
                + "if(!response.ok)throw Error();score.textContent=await response.text();"
                + "}catch{score.textContent=disconnected;}}"
                + "if(/^[a-f0-9]{32}$/.test(token)){controls.forEach(([id,action])=>{"
                + "const button=document.getElementById(id);button.hidden=false;button.onclick=()=>send(action,'POST');});"
                + "send('score','GET');timer=setInterval(()=>send('score','GET'),4000);}"
                + "</script></body></html>";
    }
}
