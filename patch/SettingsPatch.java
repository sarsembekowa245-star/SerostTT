import java.io.*;
import java.util.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.builder.MutableMethodImplementation;
import org.jf.dexlib2.builder.instruction.BuilderInstruction3rc;
import org.jf.dexlib2.writer.pool.DexPool;

class SettingsPatch {
    static boolean resume(Method m) {
        return m.getName().equals("onResume") && m.getParameterTypes().isEmpty() && m.getReturnType().equals("V");
    }
    static int find(MethodImplementation impl, String ref) {
        int i=0;
        for(var ins : impl.getInstructions()) {
            if (ins instanceof ReferenceInstruction r && r.getReference().toString().equals(ref)) return i;
            i++;
        }
        throw new IllegalStateException("Missing reference " + ref);
    }
    public static void main(String[] args) throws Exception {
        // Скрипт передаёт исходный файл главного экрана под именем classes2.dex.
        boolean main = args[0].endsWith("classes2.dex");
        String SCREEN = main ? "Lcom/ss/android/ugc/aweme/main/MainActivity;" : "Lcom/ss/android/ugc/aweme/setting/ui/SettingContainerActivity;";
        String BASE = main ? "LX/03se;->onResume()V" : "Lcom/bytedance/ies/foundation/activity/BaseActivity;->onResume()V";
        String UI = main ? "Lru/serost/panel/Appearance;" : "Lru/serost/panel/SettingsRow;";
        var source = DexFileFactory.loadDexFile(new File(args[0]), Opcodes.getDefault());
        var pool = new DexPool(source.getOpcodes());
        int edits = 0;
        for (ClassDef c:source.getClasses()) {
            if (!SCREEN.equals(c.getType())) { pool.internClass(c); continue; }
            List<Method> methods = new ArrayList<>();
            for (Method m:c.getMethods()) {
                if (!resume(m)) { methods.add(m); continue; }
                var impl = new MutableMethodImplementation(m.getImplementation());
                int pos = find(impl,BASE);
                var ref = new ImmutableMethodReference(UI,"attach",List.of("Landroid/app/Activity;"),"V");
                // У onResume() нет аргументов, поэтому последний регистр содержит this.
                impl.addInstruction(pos+1,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,impl.getRegisterCount()-1,1,ref));
                methods.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                        m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl));
                edits++;
            }
            pool.internClass(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),
                    c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods));
        }
        if(edits!=1) throw new IllegalStateException("Expected one settings screen");
        pool.writeTo(new org.jf.dexlib2.writer.io.FileDataStore(new File(args[1])));
        var output=DexFileFactory.loadDexFile(new File(args[1]),source.getOpcodes());
        var screen=output.getClasses().stream().filter(c->SCREEN.equals(c.getType())).findFirst().orElseThrow();
        for(Method m:screen.getMethods()) if(resume(m)){
            var body=m.getImplementation();
            if(find(body,UI+"->attach(Landroid/app/Activity;)V")!=find(body,BASE)+1) throw new IOException("Unexpected call position");
            System.out.println("Verified " + UI + " in " + SCREEN);
            return;
        }
        throw new IOException("No settings screen");
    }
}
