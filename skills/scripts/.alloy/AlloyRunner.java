// AlloyRunner v2 — runs both "run" and "check" commands
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collections;
import java.util.Map;

import edu.mit.csail.sdg.alloy4.A4Reporter;
import edu.mit.csail.sdg.alloy4.ErrorWarning;
import edu.mit.csail.sdg.ast.Command;
import edu.mit.csail.sdg.ast.Module;
import edu.mit.csail.sdg.parser.CompUtil;
import edu.mit.csail.sdg.translator.A4Options;
import edu.mit.csail.sdg.translator.A4Solution;
import edu.mit.csail.sdg.translator.TranslateAlloyToKodkod;
import kodkod.engine.satlab.SATFactory;

public class AlloyRunner {
    public static void main(String[] args) throws Exception {
        String path = args.length > 0 ? args[0] : "model.als";
        A4Reporter rep = new A4Reporter() {
            @Override public void warning(ErrorWarning w) {
                System.err.println("WARNING: " + w);
            }
        };
        Module world = CompUtil.parseEverything_fromFile(rep, null, path);
        A4Options opts = new A4Options();
        opts.originalFilename = path;
        // Pin the SAT backend to MiniSat (MIT) with unsat-core support.
        // Prefer the prover variant so UNSAT results carry a minimal core;
        // fall back to SAT4J (LGPL) if the native library is not available
        // on the current platform.
        SATFactory preferred = SATFactory.find("minisat.prover").orElse(null);
        opts.solver = (preferred != null && preferred.isPresent())
            ? preferred
            : SATFactory.DEFAULT;
        System.err.println("Solver: " + opts.solver.id()
            + (opts.solver == preferred ? "" : " (fallback from minisat.prover)"));

        for (Command cmd : world.getAllCommands()) {
            if (cmd.check) {
                System.out.println("===CHECK " + cmd.label + "===");
                A4Solution sol = TranslateAlloyToKodkod.execute_command(
                    rep, world.getAllReachableSigs(), cmd, opts);
                if (!sol.satisfiable()) {
                    System.out.println("NO_COUNTEREXAMPLE");
                } else {
                    System.out.println("COUNTEREXAMPLE");
                    StringWriter sw = new StringWriter();
                    sol.writeXML(new PrintWriter(sw), Collections.emptyList(), Collections.<String,String>emptyMap());
                    System.out.println(sw.toString());
                }
            } else {
                System.out.println("===RUN " + cmd.label + "===");
                A4Solution sol = TranslateAlloyToKodkod.execute_command(
                    rep, world.getAllReachableSigs(), cmd, opts);
                if (!sol.satisfiable()) {
                    System.out.println("UNSAT");
                } else {
                    StringWriter sw = new StringWriter();
                    sol.writeXML(new PrintWriter(sw), Collections.emptyList(), Collections.<String,String>emptyMap());
                    System.out.println(sw.toString());
                }
            }
            System.out.println("===END===");
            System.out.println();
        }
    }
}
