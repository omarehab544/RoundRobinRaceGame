package racegame.gui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.function.Consumer;

final class GuiLogPrintStream extends PrintStream {
    GuiLogPrintStream(PrintStream original, Consumer<String> lineConsumer) {
        super(new TeeOutputStream(original, lineConsumer), true);
    }

    private static final class TeeOutputStream extends OutputStream {
        private final PrintStream original;
        private final Consumer<String> lineConsumer;
        private final ByteArrayOutputStream currentLine = new ByteArrayOutputStream();

        private TeeOutputStream(PrintStream original, Consumer<String> lineConsumer) {
            this.original = original;
            this.lineConsumer = lineConsumer;
        }

        @Override
        public synchronized void write(int value) {
            original.write(value);
            capture(value);
        }

        @Override
        public synchronized void write(byte[] bytes, int offset, int length) throws IOException {
            original.write(bytes, offset, length);
            for (int i = offset; i < offset + length; i++) {
                capture(bytes[i] & 0xff);
            }
        }

        @Override
        public void flush() {
            original.flush();
        }

        private void capture(int value) {
            if (value == '\n') {
                String line = currentLine.toString(Charset.defaultCharset());
                currentLine.reset();
                if (isRaceLog(line)) {
                    lineConsumer.accept(line);
                }
            } else if (value != '\r') {
                currentLine.write(value);
            }
        }

        private static boolean isRaceLog(String line) {
            return line.startsWith("[WEATHER]") || line.startsWith("[EVENT]") || line.startsWith("[CAR]")
                    || line.contains(">>> WINNER");
        }
    }
}