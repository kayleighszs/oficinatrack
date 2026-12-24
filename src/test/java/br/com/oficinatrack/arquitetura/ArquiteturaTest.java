package br.com.oficinatrack.arquitetura;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Regras da arquitetura hexagonal descritas em docs/adr/0001-arquitetura-hexagonal.md.
 *
 * <p>Todas as regras valem por inteiro: qualquer violação quebra o build. Durante o Épico 11 elas ficaram
 * congeladas com as violações herdadas, que saíram módulo a módulo até o registro ficar vazio.
 */
class ArquiteturaTest {

    private static final String RAIZ = "br.com.oficinatrack";
    private static final String MODULO_COMPARTILHADO = "shared";

    private static final String[] PACOTES_DE_ADAPTADOR = {
            RAIZ + "..adapter..",
            RAIZ + ".*.api..",
            RAIZ + ".*.infra..",
            RAIZ + ".*.infrastructure.."
    };

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(RAIZ);

    @Test
    @DisplayName("domínio não depende de Spring, JPA ou Hibernate")
    void dominioNaoDependeDeFramework() {
        ArchRule regra = noClasses().that().resideInAPackage(RAIZ + ".*.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "org.hibernate..")
                .because("o domínio deve ser Java puro");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("domínio não depende de aplicação nem de adaptadores")
    void dominioNaoDependeDeCamadasExternas() {
        ArchRule regra = noClasses().that().resideInAPackage(RAIZ + ".*.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(comAplicacao(PACOTES_DE_ADAPTADOR))
                .because("as dependências apontam para dentro, em direção ao domínio");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("aplicação não depende de adaptadores, JPA nem da camada web")
    void aplicacaoNaoDependeDeAdaptadores() {
        ArchRule regra = noClasses().that().resideInAPackage(RAIZ + ".*.application..")
                .should().dependOnClassesThat().resideInAnyPackage(comDetalhesDeInfraestrutura(PACOTES_DE_ADAPTADOR))
                .because("casos de uso conhecem apenas portas e domínio");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("adaptadores de entrada não dependem de adaptadores de saída")
    void adaptadorDeEntradaNaoDependeDeAdaptadorDeSaida() {
        noClasses().that().resideInAPackage(RAIZ + "..adapter.in..")
                .should().dependOnClassesThat().resideInAPackage(RAIZ + "..adapter.out..")
                .because("a entrada chega ao domínio somente pelas portas de entrada")
                .check(CLASSES);
    }

    @Test
    @DisplayName("adaptadores de entrada chamam portas de entrada, nunca a implementação do caso de uso")
    void adaptadorDeEntradaUsaSomentePortasDeEntrada() {
        noClasses().that().resideInAPackage(RAIZ + "..adapter.in..")
                .should().dependOnClassesThat().resideInAPackage(RAIZ + "..application.service..")
                .because("controllers e filtros conhecem só a interface do caso de uso")
                .check(CLASSES);
    }

    @Test
    @DisplayName("não há mais pacotes api, infra ou infrastructure")
    void semPacotesDaEstruturaAntiga() {
        noClasses().should().resideInAnyPackage(RAIZ + ".*.api..", RAIZ + ".*.infra..", RAIZ + ".*.infrastructure..")
                .because("cada módulo se organiza em domain, application e adapter")
                .check(CLASSES);
    }

    @Test
    @DisplayName("controllers chamam portas de entrada, nunca services concretos")
    void controllersDependemDePortasDeEntrada() {
        ArchRule regra = noClasses().that().areAnnotatedWith(RestController.class)
                .should().dependOnClassesThat().areAnnotatedWith(Service.class)
                .because("o controller depende da interface do caso de uso");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("repositórios Spring Data são usados somente pelo adaptador de persistência")
    void repositoriosSomenteNoAdaptadorDePersistencia() {
        ArchRule regra = noClasses().that().resideOutsideOfPackage(RAIZ + "..adapter.out.persistence..")
                .should().dependOnClassesThat().areAssignableTo(Repository.class)
                .because("a persistência fica atrás das portas de saída");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("módulos se comunicam somente pelas portas de entrada uns dos outros")
    void modulosSeComunicamPorPortasDeEntrada() {
        ArchRule regra = classes().that().resideInAPackage(RAIZ + ".*..")
                .should(acessarOutrosModulosSomentePorPortaDeEntrada())
                .because("cada bounded context esconde seu domínio e sua persistência");

        regra.check(CLASSES);
    }

    @Test
    @DisplayName("nomes de classe revelam intenção, sem sufixos genéricos")
    void nomesSemSufixosGenericos() {
        ArchRule regra = noClasses().that(not(geradaPeloMapStruct()))
                .should().haveSimpleNameEndingWith("Impl")
                .orShould().haveSimpleNameEndingWith("Helper")
                .orShould().haveSimpleNameEndingWith("Util")
                .orShould().haveSimpleNameEndingWith("Utils")
                .orShould().haveSimpleNameEndingWith("Manager")
                .because("o nome da classe deve refletir o conceito de negócio que ela representa");

        regra.check(CLASSES);
    }

    private static ArchCondition<JavaClass> acessarOutrosModulosSomentePorPortaDeEntrada() {
        return new ArchCondition<>("acessar outros módulos somente por application.port.in") {
            @Override
            public void check(JavaClass origem, ConditionEvents eventos) {
                String moduloOrigem = modulo(origem.getPackageName());
                for (Dependency dependencia : origem.getDirectDependenciesFromSelf()) {
                    String pacoteDestino = dependencia.getTargetClass().getPackageName();
                    String moduloDestino = modulo(pacoteDestino);
                    if (moduloDestino == null
                            || moduloDestino.equals(moduloOrigem)
                            || moduloDestino.equals(MODULO_COMPARTILHADO)
                            || pacoteDestino.startsWith(RAIZ + "." + moduloDestino + ".application.port.in")) {
                        continue;
                    }
                    eventos.add(SimpleConditionEvent.violated(dependencia, dependencia.getDescription()));
                }
            }
        };
    }

    private static String modulo(String pacote) {
        if (!pacote.startsWith(RAIZ + ".")) {
            return null;
        }
        String restante = pacote.substring(RAIZ.length() + 1);
        int fimDoModulo = restante.indexOf('.');
        return fimDoModulo < 0 ? restante : restante.substring(0, fimDoModulo);
    }

    private static DescribedPredicate<JavaClass> geradaPeloMapStruct() {
        return new DescribedPredicate<>("geradas pelo MapStruct") {
            @Override
            public boolean test(JavaClass classe) {
                return classe.getAllRawInterfaces().stream().anyMatch(i -> i.isAnnotatedWith("org.mapstruct.Mapper"))
                        || classe.getAllRawSuperclasses().stream().anyMatch(s -> s.isAnnotatedWith("org.mapstruct.Mapper"));
            }
        };
    }

    private static String[] comAplicacao(String[] pacotes) {
        return concatenar(pacotes, RAIZ + ".*.application..");
    }

    private static String[] comDetalhesDeInfraestrutura(String[] pacotes) {
        return concatenar(pacotes,
                "jakarta.persistence..",
                "org.hibernate..",
                "org.springframework.data.jpa..",
                "org.springframework.data.repository..",
                "org.springframework.web..",
                "org.springframework.http..");
    }

    private static String[] concatenar(String[] base, String... extras) {
        String[] resultado = new String[base.length + extras.length];
        System.arraycopy(base, 0, resultado, 0, base.length);
        System.arraycopy(extras, 0, resultado, base.length, extras.length);
        return resultado;
    }
}
