package pt.padel.marcador;

final class RemotePairing {
    private static final String WATCH_PREFIX = "pt.padel.marcador.WATCH.";

    private RemotePairing() {}

    static String watchAction(String token) {
        return WifiRemoteHttp.validToken(token) ? WATCH_PREFIX + token : null;
    }

    static int watchSlot(String[] tokens, String action, int button) {
        if (action == null || button < 0 || button > 3) return -1;
        for (int slot = 0; slot < tokens.length; slot++) {
            if (action.equals(watchAction(tokens[slot]))) return slot;
        }
        return -1;
    }
}
