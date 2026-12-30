package net.elytrarace.fitness;

import com.sun.source.tree.CatchTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ThrowTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.UnionTypeTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Finds broad catch blocks that neither log nor throw, in one Java source.
 *
 * <p>ArchUnit records the calls inside a {@code try} block but nothing about its handlers, so this reads the source
 * with the JDK's own parser. It parses only and resolves no types, which gives two naming conventions:
 * <ul>
 * <li>broad means a caught type written {@code Exception}, {@code Throwable} or {@code RuntimeException}, alone or
 * in a multi-catch;
 * <li>logging means a call of a level method on a receiver named {@code LOGGER}, {@code logger} or {@code log} (the
 * name the persistence module gives its {@code StatsLog}), or on a fluent chain that starts there. Logging through a
 * helper method is not seen.
 * </ul>
 * A {@code throw} counts only when the handler itself executes it, not when a lambda or class declared in the handler
 * holds it. One {@code throw} or log call anywhere in the handler is enough: the paths through it are not analysed.
 */
final class SwallowedCatches {

    private static final Set<String> BROAD = Set.of("Exception", "Throwable", "RuntimeException",
            "java.lang.Exception", "java.lang.Throwable", "java.lang.RuntimeException");

    private static final Set<String> LOGGERS = Set.of("LOGGER", "logger", "log");

    private static final Set<String> LEVELS = Set.of("trace", "debug", "info", "warn", "error", "log");

    private SwallowedCatches() {
    }

    /**
     * The swallowing catch blocks of {@code source}.
     *
     * @param path the name the findings carry
     * @param source the text of one compilation unit
     * @return one {@code path#method} entry per catch block, in source order; a catch outside any method carries the
     *         name of its class
     * @throws IllegalStateException if the source does not parse
     */
    static List<String> inSource(String path, String source) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///Source.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source;
            }
        };
        JavacTask task = (JavacTask) compiler.getTask(null, null, diagnostics, List.of("-proc:none"), null,
                List.of(file));
        List<String> found = new ArrayList<>();
        try {
            for (CompilationUnitTree unit : task.parse()) {
                new Finder(path, found).scan(unit, "");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("%s could not be read".formatted(path), exception);
        }
        diagnostics.getDiagnostics().stream()
                .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
                .findFirst()
                .ifPresent(error -> {
                    throw new IllegalStateException("%s does not parse: %s".formatted(path, error.getMessage(null)));
                });
        return found;
    }

    /** Walks a compilation unit, carrying the name of the enclosing method or class. */
    private static final class Finder extends TreeScanner<Void, String> {

        private final String path;
        private final List<String> found;

        private Finder(String path, List<String> found) {
            this.path = path;
            this.found = found;
        }

        @Override
        public Void visitClass(ClassTree node, String enclosing) {
            return super.visitClass(node, node.getSimpleName().toString());
        }

        @Override
        public Void visitMethod(MethodTree node, String enclosing) {
            return super.visitMethod(node, node.getName().toString());
        }

        @Override
        public Void visitCatch(CatchTree node, String enclosing) {
            if (isBroad(node.getParameter().getType()) && !new Handling().handles(node)) {
                found.add("%s#%s".formatted(path, enclosing));
            }
            return super.visitCatch(node, enclosing);
        }

        private static boolean isBroad(Tree type) {
            if (type instanceof UnionTypeTree union) {
                return union.getTypeAlternatives().stream().anyMatch(Finder::isBroad);
            }
            return BROAD.contains(type.toString());
        }
    }

    /** Looks through one handler for a log call or a {@code throw}. */
    private static final class Handling extends TreeScanner<Void, Boolean> {

        private boolean handled;

        boolean handles(CatchTree node) {
            scan(node.getBlock(), false);
            return handled;
        }

        @Override
        public Void visitThrow(ThrowTree node, Boolean deferred) {
            handled |= !deferred;
            return super.visitThrow(node, deferred);
        }

        @Override
        public Void visitLambdaExpression(LambdaExpressionTree node, Boolean deferred) {
            return super.visitLambdaExpression(node, true);
        }

        @Override
        public Void visitClass(ClassTree node, Boolean deferred) {
            return super.visitClass(node, true);
        }

        @Override
        public Void visitMethodInvocation(MethodInvocationTree node, Boolean deferred) {
            if (node.getMethodSelect() instanceof MemberSelectTree select
                    && LEVELS.contains(select.getIdentifier().toString())
                    && startsAtLogger(select.getExpression())) {
                handled = true;
            }
            return super.visitMethodInvocation(node, deferred);
        }

        /** Whether the receiver is a logger, a field of one name such as {@code Type.LOGGER}, or a chain from one. */
        private static boolean startsAtLogger(ExpressionTree receiver) {
            return switch (receiver) {
                case MethodInvocationTree call -> call.getMethodSelect() instanceof MemberSelectTree select
                        && startsAtLogger(select.getExpression());
                case MemberSelectTree select -> LOGGERS.contains(select.getIdentifier().toString());
                default -> LOGGERS.contains(receiver.toString());
            };
        }
    }
}
