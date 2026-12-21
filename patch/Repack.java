import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;

class Repack {
    static class Counter extends FilterOutputStream {
        long offset;
        Counter(OutputStream stream) { super(stream); }
        public void write(int b) throws IOException { out.write(b); offset++; }
        public void write(byte[] b,int start,int length) throws IOException {
            out.write(b,start,length); offset+=length;
        }
    }
    public static void main(String[] args) throws IOException {
        Counter count = new Counter(new BufferedOutputStream(Files.newOutputStream(Path.of(args[1]))));
        try (ZipFile source = new ZipFile(args[0]); ZipOutputStream zip = new ZipOutputStream(count)) {
            zip.setLevel(5);
            var entries = source.entries();
            while(entries.hasMoreElements()) {
                var old = entries.nextElement();
                String name = old.getName();
                if (name.matches("META-INF/[^/]+[.](RSA|SF|MF|DSA|EC)") || name.equals(args[2]) || name.equals(args[4])) continue;
                ZipEntry entry = new ZipEntry(name);
                if (old.getMethod() == ZipEntry.STORED) {
                    entry.setMethod(ZipEntry.STORED);
                    entry.setSize(old.getSize());
                    entry.setCrc(old.getCrc());
                    // Начало данных несжатых библиотек выравниваем по 16 КиБ, остальных файлов по 4 байтам.
                    int align = name.endsWith(".so") ? 16384 : 4;
                    int pad = (int)(-(count.offset + 30 + name.getBytes(UTF_8).length) & (align-1));
                    if (pad != 0) {
                        while (pad < 8) pad += align;
                        byte[] extra = new byte[pad];
                        extra[0] = 0x35; extra[1] = (byte)0xd9;
                        extra[2] = (byte)(pad-4); extra[3] = (byte)((pad-4)>>8);
                        extra[4] = (byte)align; extra[5] = (byte)(align>>8);
                        entry.setExtra(extra);
                    }
                }
                zip.putNextEntry(entry);
                try(var in=source.getInputStream(old)) { in.transferTo(zip); }
                zip.closeEntry();
            }
            for (int i=2;i<args.length;i+=2) {
                zip.putNextEntry(new ZipEntry(args[i]));
                Files.copy(Path.of(args[i+1]),zip);
                zip.closeEntry();
            }
        }
    }
}
