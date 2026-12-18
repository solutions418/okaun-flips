package io.github.solutions418.okaunflips;

/** A coin that returns a fixed sequence, e.g. "HTTH". */
final class Script implements Coin {
    private final String seq;
    private int i;

    Script(String seq) {
        this.seq = seq.replace(" ", "");
    }

    @Override
    public boolean heads() {
        if (i >= seq.length()) throw new AssertionError("Script ran out after " + i + " coins");
        return seq.charAt(i++) == 'H';
    }

    int used() {
        return i;
    }
}
