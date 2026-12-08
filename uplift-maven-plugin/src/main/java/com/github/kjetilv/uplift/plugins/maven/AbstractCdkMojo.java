package com.github.kjetilv.uplift.plugins.maven;

import com.github.kjetilv.uplift.plugins.core.CdkApp;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.apache.maven.model.Dependency;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Parameter;

/// Base for the goals that generate the throwaway CDK application.
@SuppressWarnings("ProtectedField")
public abstract class AbstractCdkMojo extends AbstractUpliftMojo {

    /// Defaults to the jar this module builds.
    @Parameter(property = "uplift.stackbuilderJar")
    protected File stackbuilderJar;

    /// Empty means "take the first Consumer<Stack> found in the jar".
    @Parameter(property = "uplift.stackbuilderClass")
    protected String stackbuilderClass;

    /// Generates the CDK application unless one is already there.
    ///
    /// Gradle chained the deploy task onto uplift-bootstrap onto uplift-init, so the app was
    /// always generated first. Maven has no such chain for a directly invoked goal, and the
    /// plugin is published on its own, so each goal that drives the container has to be able
    /// to stand alone.
    ///
    /// The test is for `cdk.json`, not for the directory: [#cdkApp()] creates the
    /// directory. Generating is not idempotent either. `CdkApp.initialize` starts by
    /// clearing the directory, which would take `cdk.out` and the synthesised template
    /// with it, so this must not run when an app is already present.
    ///
    /// An "is it there" test cannot tell a fresh app from one generated against different
    /// dependencies. That is why build.sh still runs `uplift:init` explicitly as the
    /// normal path. This is the fallback for a goal typed by hand, not a replacement.
    protected final void ensureCdkApp() throws MojoExecutionException {
        if (Files.isRegularFile(cdkApp().resolve("cdk.json"))) {
            getLog().info("Using the CDK app already in " + cdkApp());
            return;
        }
        initCdkApp();
    }

    protected final void initCdkApp() throws MojoExecutionException {
        new CdkApp(
                        cdk(),
                        resolvedStackbuilderJar(),
                        stackbuilderClass == null ? "" : stackbuilderClass,
                        account,
                        region,
                        stack(),
                        declaredDependencies())
                .initialize();
    }

    /// The jar holding the stack builder.
    ///
    /// When these goals are invoked directly, rather than bound to a phase, the package
    /// phase has not run and the project artifact has no file yet. The built jar is then
    /// looked up where package would have put it, so that both \`mvn package uplift:init\`
    /// and a bare \`mvn uplift:init\` after an earlier build work.
    private Path resolvedStackbuilderJar() throws MojoExecutionException {
        if (stackbuilderJar != null) {
            return stackbuilderJar.toPath();
        }
        File attached =
                project.getArtifact() == null ? null : project.getArtifact().getFile();
        if (attached != null) {
            return attached.toPath();
        }
        Path built = Path.of(project.getBuild().getDirectory())
                .resolve(project.getBuild().getFinalName() + ".jar");
        if (!Files.isRegularFile(built)) {
            throw new MojoExecutionException("No jar to read the stack builder from. Expected " + built
                    + ". Run `mvn package` first, or bind this goal to a phase after package.");
        }
        return built;
    }

    /// Declared dependencies, not resolved ones. The Gradle version read the declared
    /// dependencies of compileClasspath, so using the resolved set here would inject the
    /// whole transitive tree into the generated CDK pom.
    private List<CdkApp.Dependency> declaredDependencies() {
        return project.getDependencies().stream()
                .filter(dependency -> !"test".equals(dependency.getScope()))
                .filter(AbstractCdkMojo::isJar)
                .filter(dependency -> !AWS.contains(dependency.getGroupId() + ":" + dependency.getArtifactId()))
                .map(dependency -> new CdkApp.Dependency(
                        dependency.getGroupId(), dependency.getArtifactId(), dependency.getVersion()))
                .toList();
    }

    /// CDK brings its own copies of these, so they are not injected into the generated pom.
    private static final Set<String> AWS =
            Set.of("software.amazon.awscdk:aws-cdk-lib", "software.constructs:constructs");

    /// Only jars belong on the CDK app's classpath. The lambda zips are declared as
    /// dependencies purely to move them between modules, and the container has no
    /// repository to resolve them from anyway.
    private static boolean isJar(Dependency dependency) {
        String type = dependency.getType();
        return type == null || type.isBlank() || "jar".equals(type);
    }
}
