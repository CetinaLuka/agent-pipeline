package si.podjetje.potninalogi.pravila;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.conditions.ArchPredicates.are;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

/**
 * Pravila iz AGENTS.md, zapisana kot izvršljiva preverjanja.
 * V cevovodu se zaženejo v koraku »Lint in pravila« (mvn test -Dgroups=pravila).
 */
@Tag("pravila")
class PravilaProjektaTest {

    private static final String PAKET = "si.podjetje.potninalogi";
    private static JavaClasses razredi;

    @BeforeAll
    static void uvozi() {
        razredi = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(PAKET);
    }

    @Test
    @DisplayName("AGENTS.md: entitet nikoli ne vračaj neposredno v odzivih API")
    void kontrolerjiNeVracajoEntitet() {
        methods().that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
                .and().arePublic()
                .should().notHaveRawReturnType(are(annotatedWithEntity()))
                .because("DTO-ji morajo biti ločeni od JPA entitet (AGENTS.md › Konvencije)")
                .check(razredi);
    }

    @Test
    @DisplayName("AGENTS.md: vsi končni naslovi REST so pod /api")
    void kontrolerjiSoPodApi() {
        classes().that().areAnnotatedWith(RestController.class)
                .should(imetiPotPodApi())
                .because("vsi končni naslovi REST naj bodo pod /api/... (AGENTS.md › Konvencije)")
                .check(razredi);
    }

    @Test
    @DisplayName("Spletni sloj ne dostopa neposredno do repozitorijev")
    void spletniSlojNeUporabljaRepozitorijev() {
        noClasses().that().resideInAPackage(PAKET + ".web..")
                .should().dependOnClassesThat(resideInAPackage(PAKET + ".repo.."))
                .because("zaščita dostopa in preverjanje stanj morata biti v storitvi (AGENTS.md › Varnost)")
                .check(razredi);
    }

    @Test
    @DisplayName("Entitete niso odvisne od DTO-jev, storitev ali spletnega sloja")
    void entiteteSoNeodvisne() {
        noClasses().that().resideInAPackage(PAKET + ".model..")
                .should().dependOnClassesThat(resideInAPackage(PAKET + ".dto..")
                        .or(resideInAPackage(PAKET + ".service.."))
                        .or(resideInAPackage(PAKET + ".web..")))
                .check(razredi);
    }

    @Test
    @DisplayName("Brez @Autowired na poljih (konstruktorsko vstavljanje)")
    void brezVstavljanjaVPolja() {
        noFields().should().beAnnotatedWith(Autowired.class).check(razredi);
    }

    private static com.tngtech.archunit.base.DescribedPredicate<JavaClass> annotatedWithEntity() {
        return new com.tngtech.archunit.base.DescribedPredicate<>("JPA entiteta (@Entity)") {
            @Override
            public boolean test(JavaClass razred) {
                return razred.isAnnotatedWith(Entity.class);
            }
        };
    }

    private static ArchCondition<JavaClass> imetiPotPodApi() {
        return new ArchCondition<>("imeti @RequestMapping s potjo, ki se začne z /api") {
            @Override
            public void check(JavaClass razred, ConditionEvents dogodki) {
                boolean ok = razred.isAnnotatedWith(RequestMapping.class)
                        && Arrays.stream(razred.getAnnotationOfType(RequestMapping.class).value())
                        .allMatch(pot -> pot.startsWith("/api"));
                dogodki.add(new SimpleConditionEvent(razred, ok,
                        razred.getName() + (ok ? " je pod /api" : " nima poti pod /api")));
            }
        };
    }
}
