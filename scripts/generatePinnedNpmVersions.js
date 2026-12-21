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
 * from the package of the React components that brings them instead.
 *
 * A module names that package with `--react-package=<npm-name>`, which the
 * root pom passes from the `react.components.package` property of the module.
 * The package is then written for the React mode, with the `@vaadin` packages
 * of the module as its `exclusions`, and at their version, which the React
 * components are released with. A module that no React package brings, such
 * as a theme, sets the property to `none` and gets no React entry. A module
 * that declares `@vaadin` packages without setting the property stops the
 * build, so that a new module cannot silently leave its web components to be
 * installed one by one in a React application.
 *
 * Several modules declare the same React package, each with only its own
 * packages as the exclusions. Flow merges the entries of all versions files and
 * combines their exclusions. An application gets a React package only when a
 * module that declares it is on its classpath, so `@vaadin/react-components-pro`
 * is installed only along with a commercial component module.
 *
 * Usage:
 *   node generatePinnedNpmVersions.js <source-dir> <output-file> [--react-package=<npm-name>]
 *
 * Example
 *   node ../../scripts/generatePinnedNpmVersions.js src/main/java \
 *     target/classes/META-INF/VAADIN/versions/vaadin-text-field-flow-versions.json
 */

const fs = require('fs');
const path = require('path');

const REACT_PACKAGE_OPTION = '--react-package=';
const options = process.argv.slice(4);
if (
  process.argv.length < 4 ||
  options.length > 1 ||
  options.some((option) => !option.startsWith(REACT_PACKAGE_OPTION))
) {
  console.error('Usage: node generatePinnedNpmVersions.js <source-dir> <output-file> [--react-package=<npm-name>]');
  process.exit(1);
}

const sourceDir = process.argv[2];
const outputFile = process.argv[3];
// Empty when the module does not set the property, and `none` for a module
// that no React package brings.
const REACT_PACKAGE_NONE = 'none';
const reactPackageOption = options.length > 0 ? options[0].substring(REACT_PACKAGE_OPTION.length) : '';
const reactPackage = reactPackageOption === REACT_PACKAGE_NONE ? '' : reactPackageOption;
const mode = 'lit';

const ANNOTATION_REGEX = /@NpmPackage\s*\(\s*value\s*=\s*"([^"]+)"\s*,\s*version\s*=\s*"([^"]+)"\s*\)/g;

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

// The React components are released with the web components they wrap, so
// they carry the version the module declares for its own `@vaadin` packages
// rather than one written down a second time. Other packages of the module,
// such as the libraries a web component is built on, have versions of their
// own and say nothing about it.
const brought = npmNames.filter((npmName) => npmName.startsWith('@vaadin/'));
if (brought.length > 0 && !reactPackageOption) {
  console.error(
    `${sourceDir} declares ${brought.join(', ')} but no React package that brings them. Set the react.components.package property of the module to that package, or to '${REACT_PACKAGE_NONE}' if no React package brings them.`
  );
  process.exit(1);
}
if (reactPackage) {
  const versionsDeclared = [...new Set(brought.map((npmName) => npmPackages[npmName].version))];
  if (versionsDeclared.length !== 1) {
    console.error(
      `${reactPackage} takes the version of the @vaadin packages of ${sourceDir}, which declares ${
        versionsDeclared.length === 0 ? 'none' : `several: ${versionsDeclared.join(', ')}`
      }`
    );
    process.exit(1);
  }
  versions[entryName(reactPackage)] = {
    exclusions: brought,
    jsVersion: versionsDeclared[0],
    mode: 'react',
    npmName: reactPackage
  };
}

const content = `${JSON.stringify(versions, null, 4)}\n`;

fs.mkdirSync(path.dirname(outputFile), { recursive: true });
fs.writeFileSync(outputFile, content);

const pinned = [
  `${npmNames.join(', ')} for mode ${mode}`,
  reactPackage ? `${reactPackage} for mode react` : undefined
].filter(Boolean);

console.log(`Wrote ${outputFile} pinning ${pinned.join(' and ')}`);
