// Run from source against the module classes already produced by the Android build.
import com.handscript.app.ai.local.*;
import com.handscript.app.ai.model.*;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;
import java.util.List;
import java.util.Set;

class WrongAnswer {
    static ExerciseSolution check(String lang, String question, String answer) throws Exception {
        var item = new ExerciseSolution("1a", question, List.of(),
            List.of(new SolutionStep(1, question, null)), answer, null,
            new VerificationInfo(true, "untrusted", ""), null, List.of(), 1, List.of());
        var document = new SolutionDocument(1,"synthetic",lang,"mathematics",
            List.of(item),List.of(),"synthetic","working");
        var pages = List.of(new WorksheetPage("1a) "+question,null,false));
        SolutionDocument checked = BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE,
            (scope, continuation) -> new HybridWorksheetSolver().check(pages,document,Set.of(1),continuation));
        if (checked.getExercises().size()!=1) throw new AssertionError("Unexpected count");
        return checked.getExercises().getFirst();
    }

    public static void main(String[] args) throws Exception {
        for (String lang: List.of("de","en")) {
            for (int i=0;i<50;i++) {
                int x=2+i, y=3+(i%7);
                String question = (lang.equals("de")?"Berechne ":"Calculate ") + switch(i%5) {
                    case 0 -> x+" + "+y;
                    case 1 -> x+" - "+y;
                    case 2 -> x+" · "+y;
                    case 3 -> (x*y)+" / "+y;
                    default -> lang.equals("de") ?
                        "die mittlere Geschwindigkeit in m/s für "+(x*y)+" m in "+y+" s.":
                        "the average speed in m/s for "+(x*y)+" m in "+y+" s.";
                };
                int exact=switch(i%5) {
                    case 0 -> x+y;
                    case 1 -> x-y;
                    case 2 -> x*y;
                    default -> x;
                };
                String suffix=i%5==4 ? " m/s":"";
                var good=check(lang, question, exact+suffix);
                if (good.getVerification()==null || !good.getVerification().getVerified() ||
                    good.getVerification().getMethod().equals("untrusted") ||
                    !good.getFinalResult().equals(exact+suffix)) throw new AssertionError("Good "+lang+" "+i);
                var bad=check(lang, question, (exact+1)+suffix);
                if (!bad.getFinalResult().isEmpty() || bad.getVerification()!=null ||
                    !bad.getSteps().isEmpty() || bad.getUncertainty()==null ||
                    bad.getUncertainty().isBlank()) throw new AssertionError("Wrong "+lang+" "+i);
            }
            // No local fact-check is available for free prose. Never claim it was verified.
            var free=check(lang,lang.equals("de")?"Nenne eine Farbe.":"Name a colour.","9999");
            if (free.getVerification()!=null || !free.getFinalResult().equals("9999"))
                throw new AssertionError("Review free-prose behaviour");
            System.out.println(lang+" PASS 50 verified, 50 rejected, 1 free-text limit reproduced");
        }
    }
}
