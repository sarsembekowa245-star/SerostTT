import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

class Package {
    // Use a complete ZIP extra field for four-byte alignment, including short padding.
    static void add(ZipOutputStream zip, int offset, String name, byte[] bytes) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        CRC32 crc = new CRC32();
        crc.update(bytes);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(bytes.length);
        entry.setCrc(crc.getValue());
        int pad = -(offset + 30 + name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length) & 3;
        if (pad != 0) {
            pad += 4;
            byte[] extra = new byte[4 + pad];
            extra[0] = 0x53;
            extra[1] = 0x54;
            extra[2] = (byte) pad;
            entry.setExtra(extra);
        }
        zip.putNextEntry(entry);
        zip.write(bytes);
        zip.closeEntry();
    }
    public static void main(String[] args) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipFile source = new ZipFile(args[0]); ZipOutputStream zip = new ZipOutputStream(buffer)) {
            var entries = source.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                try (var in = source.getInputStream(entry)) {
                    add(zip, buffer.size(), entry.getName(), in.readAllBytes());
                }
            }
            add(zip, buffer.size(), "classes.dex", Files.readAllBytes(Path.of(args[1])));
        }
        Files.write(Path.of(args[2]), buffer.toByteArray());
    }
}
