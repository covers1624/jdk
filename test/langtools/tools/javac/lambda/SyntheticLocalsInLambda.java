import java.io.File;
import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.instruction.LocalVariable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/*
 * @test
 * @summary Ensure that Javac Synthetic locals are not emitted into bytecode.
 * @compile -g SyntheticLocalsInLambda.java
 * @run main SyntheticLocalsInLambda
 */
public class SyntheticLocalsInLambda {

    public static void main(String[] args) throws IOException {
        ensureLocalsMatchLambda(
                getTestClassFile(ArrayForEach.class),
                Set.of("this", "value")
        );
        ensureLocalsMatchLambda(
                getTestClassFile(InstanceofPattern.class),
                Set.of("this", "str")
        );
    }

    private static void ensureLocalsMatchLambda(ClassModel cNode, Set<String> expected) {
        var method = findMethod(cNode);
        var code = method.code().orElseThrow();
        List<String> variables = new ArrayList<>();
        for (CodeElement codeElement : code.elementList()) {
            if (codeElement instanceof LocalVariable var) {
                variables.add(var.name().stringValue());
            }
        }
        var unexpected = variables.stream()
                .filter(e -> !expected.contains(e))
                .toList();

        if (unexpected.isEmpty()) return;

        throw new Error("Unexpected local variables in lambda. Class " + cNode.thisClass().name().stringValue() + ", Variables: " + unexpected);
    }

    private static MethodModel findMethod(ClassModel cNode) {
        for (ClassElement classElement : cNode.elementList()) {
            if (!(classElement instanceof MethodModel method)) continue;
            if (method.methodName().stringValue().startsWith("lambda$test$")) {
                return method;
            }
        }
        throw new RuntimeException("Did not find lambda method.");
    }

    private static ClassModel getTestClassFile(Class<?> c) throws IOException {
        var file = Path.of(
                System.getProperty("test.classes"),
                c.getName() + ".class"
        );
        return ClassFile.of().parse(file);
    }

    static abstract class ArrayForEach {

        public Runnable test() {
            return () -> {
                // 3 synthetic locals for the array, length, and index.
                for (var value : getObjects()) {
                    System.out.println(value);
                }
            };
        }

        public abstract Object[] getObjects();
    }

    static abstract class InstanceofPattern {

        public Runnable test() {
            return () -> {
                // Synthetic local temporarily storing the result of getObject.
                if (getObject() instanceof String str) {
                    System.out.println(str);
                }
            };
        }

        public abstract Object getObject();
    }
}
