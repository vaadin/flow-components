#!/usr/bin/env node

/**
 * Generates the versions file that pins the npm versions of the packages a
 * module ships, from the `@NpmPackage` annotations of that module.
 *
 * Flow reads every json file of `META-INF/VAADIN/versions/` on the classpath
 * and pins the packages they declare for npm/pnpm/bun, so the version the Java
 * code of a module was written against is the version applications resolve,
 * without the platform having to declare it. Generating the file from the
 * annotations keeps that version in one place, the annotation itself.
 *
 * The script is automatically run in the Maven build of every module declaring
 * `exec-maven-plugin`, which the root pom configures for it. A module that
 * declares no npm package has nothing to pin, and no file is written for it.
 *
 * A package declared by several modules is expected to have the same version
 * everywhere, which is what the annotation update keeps it at. Flow merges the
 * versions files of all modules, warning about a package whose version differs
 * between them and pinning the newest of the two.
 *
 * The packages are pinned for the Lit mode, as the web components of a Flow
 * component are what a Lit application installs; a React application gets them
 * from the React components packages instead.
 *
 * A class annotated with `@BundledIn(ReactBundle.CORE)` or
 * `@BundledIn(ReactBundle.PRO)` declares that its `@vaadin/*` packages come
 * with `@vaadin/react-components` or `@vaadin/react-components-pro`. Each React
 * components package the module's classes are bundled in is written for the
 * React mode. Its `exclusions` are those packages. Its version is theirs, since
 * the React components are released with them. Flow merges the versions files
 * of all modules and combines their exclusions. So a React application installs
 * `@vaadin/react-components-pro` only when it uses a module bundled in it.
 *
 * The annotation is read per source file: it covers every `@vaadin/*` package
 * declared in that file. A source file declaring a `@vaadin/*` package without
 * the annotation stops the build, unless all its packages are in
 * `UNBUNDLED_PACKAGES`.
 *
 * Usage:
 *   node generatePinnedNpmVersions.js <source-dir> <output-file>
 *
 * Example
 *   node ../../scripts/generatePinnedNpmVersions.js src/main/java \
 *     target/classes/META-INF/VAADIN/versions/vaadin-text-field-flow-versions.json
 */

const fs = require('fs');
const path = require('path');

if (process.argv.length !== 4) {
  console.error('Usage: node generatePinnedNpmVersions.js <source-dir> <output-file>');
  process.exit(1);
}

const sourceDir = process.argv[2];
const outputFile = process.argv[3];
const mode = 'lit';

const ANNOTATION_REGEX = /@NpmPackage\s*\(\s*value\s*=\s*"([^"]+)"\s*,\s*version\s*=\s*"([^"]+)"\s*\)/g;

// Matches a `@BundledIn(...)` annotation, and then the one form of it that can
// be read, so that an annotation in any other form stops the build rather than
// being skipped.
const BUNDLED_IN = /@BundledIn\b/;
const BUNDLED_IN_REGEX = /@BundledIn\s*\(\s*ReactBundle\.(\w+)\s*\)/g;
const REACT_BUNDLES = {
  CORE: '@vaadin/react-components',
  PRO: '@vaadin/react-components-pro'
};

// The `@vaadin/*` packages that are declared without `@BundledIn`, as no React
// components package brings them: the themes.
const UNBUNDLED_PACKAGES = ['@vaadin/aura', '@vaadin/vaadin-lumo-styles', '@vaadin/vaadin-themable-mixin'];

function javaFiles(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const file = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      return javaFiles(file);
    }
    return entry.name.endsWith('.java') ? [file] : [];
  });
}

/**
 * Reads the npm packages the module declares, by package name. A package
 * declared by several components of the module, as the components of one web
 * component are, is expected to be declared with the same version everywhere.
 */
function readNpmPackages(sources) {
  const packages = {};
  sources.forEach(({ file, content }) => {
    for (const [, npmName, version] of content.matchAll(ANNOTATION_REGEX)) {
      const declared = packages[npmName];
      if (declared && declared.version !== version) {
        console.error(
          `Conflicting versions for ${npmName}: '${declared.version}' in ${declared.file} and '${version}' in ${file}`
        );
        process.exit(1);
      }
      packages[npmName] = { version, file };
    }
  });
  return packages;
}

/**
 * Reads the React components packages the classes of the module are bundled
 * in, from their `@BundledIn` annotations, mapped to the `@vaadin/*` packages
 * of those classes. A module that declares none, such as a theme, is the normal
 * case.
 *
 * An annotation that cannot be read, or a source file whose `@vaadin/*`
 * packages are not bundled, stops the build rather than silently shipping a
 * versions file without the React components. That would leave a React
 * application installing the web components next to them.
 */
function readReactBundles(sources) {
  const bundles = {};
  const bundledBy = {};
  sources.forEach(({ file, content }) => {
    const declared = [...content.matchAll(ANNOTATION_REGEX)]
      .map(([, npmName]) => npmName)
      .filter((npmName) => npmName.startsWith('@vaadin/'));
    const annotated = (content.match(new RegExp(BUNDLED_IN.source, 'g')) || []).length;
    const readable = [...content.matchAll(BUNDLED_IN_REGEX)].map(([, bundle]) => bundle);
    if (annotated === 0) {
      const unbundled = declared.filter((npmName) => !UNBUNDLED_PACKAGES.includes(npmName));
      if (unbundled.length > 0) {
        console.error(`${file} declares ${unbundled.join(', ')} without @BundledIn(ReactBundle.<name>)`);
        process.exit(1);
      }
      return;
    }
    if (readable.length !== annotated) {
      console.error(`${file} declares @BundledIn in another form than @BundledIn(ReactBundle.<name>)`);
      process.exit(1);
    }
    const fileBundles = [...new Set(readable)];
    if (fileBundles.length !== 1) {
      console.error(`${file} declares several React components packages: ${fileBundles.join(', ')}`);
      process.exit(1);
    }
    const reactName = REACT_BUNDLES[fileBundles[0]];
    if (!reactName) {
      console.error(`${file} is bundled in an unknown ReactBundle.${fileBundles[0]}`);
      process.exit(1);
    }
    if (declared.length === 0) {
      console.error(`${file} declares @BundledIn but no @vaadin/* package with @NpmPackage`);
      process.exit(1);
    }
    declared.forEach((npmName) => {
      const other = bundledBy[npmName];
      if (other && other.reactName !== reactName) {
        console.error(`${npmName} is bundled in ${other.reactName} in ${other.file} and in ${reactName} in ${file}`);
        process.exit(1);
      }
      bundledBy[npmName] = { reactName, file };
      bundles[reactName] = bundles[reactName] || new Set();
      bundles[reactName].add(npmName);
    });
  });
  return Object.fromEntries(Object.entries(bundles).map(([reactName, bundled]) => [reactName, [...bundled].sort()]));
}

// Read every source once: both the npm packages and the React components
// packages come out of the same files.
const sources = fs.existsSync(sourceDir)
  ? javaFiles(sourceDir).map((file) => ({ file, content: fs.readFileSync(file, 'utf8') }))
  : [];

const npmPackages = readNpmPackages(sources);
const npmNames = Object.keys(npmPackages).sort();

// A module without Java sources or without a single annotation ships no npm
// package, so there is nothing for it to pin. Writing an empty versions file
// would only add a file that declares nothing to its jar.
if (npmNames.length === 0) {
  console.log(`No @NpmPackage annotation found in ${sourceDir}, so there is no version to pin`);
  fs.rmSync(outputFile, { force: true });
  process.exit(0);
}

// The name of an entry is only a label; Flow identifies a package by its
// npmName. Use the package name without the scope, as the platform does.
function entryName(npmName) {
  return npmName.replace(/^@[^/]+\//, '');
}

const versions = {};
npmNames.forEach((npmName) => {
  versions[entryName(npmName)] = {
    jsVersion: npmPackages[npmName].version,
    mode,
    npmName
  };
});

// The React components are released with the components they wrap, so they
// carry the version the module declares for those packages rather than one
// written down a second time.
const reactBundles = readReactBundles(sources);
const reactNames = Object.keys(reactBundles).sort();
reactNames.forEach((reactName) => {
  const bundled = reactBundles[reactName];
  const versionsDeclared = [...new Set(bundled.map((npmName) => npmPackages[npmName].version))];
  if (versionsDeclared.length !== 1) {
    console.error(
      `${reactName} takes the version of the packages it brings, which ${sourceDir} declares with several: ${versionsDeclared.join(', ')}`
    );
    process.exit(1);
  }
  versions[entryName(reactName)] = {
    exclusions: bundled,
    jsVersion: versionsDeclared[0],
    mode: 'react',
    npmName: reactName
  };
});

const content = `${JSON.stringify(versions, null, 4)}\n`;

fs.mkdirSync(path.dirname(outputFile), { recursive: true });
fs.writeFileSync(outputFile, content);

const pinned = [
  `${npmNames.join(', ')} for mode ${mode}`,
  reactNames.length > 0 ? `${reactNames.join(', ')} for mode react` : undefined
].filter(Boolean);

console.log(`Wrote ${outputFile} pinning ${pinned.join(' and ')}`);
