package pt.padel.marcador;

public final class RemotePairingTest {
    private static void expect(boolean valid, String assertion) {
        if (!valid) throw new AssertionError(assertion);
    }

    public static void main(String[] args) {
        String key = "10".repeat(16);
        String replacement = "ab".repeat(16);
        String original = "pt.padel.marcador.WATCH." + key;
        expect(original.equals(RemotePairing.watchAction(key)), "the app and the watch must use the same private action");
        expect(RemotePairing.watchSlot(new String[] {replacement, key}, original, 1) == 1,
                "a valid pairing can only control its assigned slot");
        expect(RemotePairing.watchSlot(new String[] {replacement}, original, 1) == -1, "rotation revokes the old action");
        expect(RemotePairing.watchSlot(new String[] {key}, original, 4) == -1, "unsupported button events are ignored");
        expect(RemotePairing.watchSlot(new String[] {key}, "nodomain.freeyourgadget.gadgetbridge.ButtonPressed", 1) == -1,
                "the old shared action must not score");
        expect(RemotePairing.watchAction("malformed") == null, "only valid credentials can register a receiver");
        System.out.println("Gadgetbridge remote authorization passed.");
    }
}
