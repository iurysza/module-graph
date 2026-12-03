# Empty intermediate modules

The graph lists Gradle modules and the project dependencies between them. It is not a dump of every project object Gradle creates for a path.

## Placeholders

`include(":features:foo:api")` creates three projects:

| Path | Typical contents |
| --- | --- |
| `:features` | directory only |
| `:features:foo` | directory only |
| `:features:foo:api` | `build.gradle.kts` and plugins |

`:features` and `:features:foo` are path placeholders. Issue #107 shows them as dependency targets and as nested-subgraph nodes beside the real `api` / `impl` leaves.

## Concrete module

Each project records `ProjectInfo.concreteModule` from its own project, during snapshot. A project is concrete when either check is true:

- It has a build script: `project.buildFile`, `build.gradle`, or `build.gradle.kts` in the project directory.
- A plugin other than `org.gradle.help-tasks` is applied. That includes a plugin applied from the root build script onto a project that has no build file of its own.

`org.gradle.help-tasks` is applied to every project, so it is ignored. A future Gradle that applies another implicit plugin to every project would make placeholders look concrete until that id is added to the same set.

A dependency target missing from the snapshot is treated as concrete. `CreateModuleGraphTask` does not read another project's files. The settings plugin snapshots every project, which is what makes the check cover a multi-project build. The single-project plugin only knows the project it is applied to.

## Graph output

`includeEmptyIntermediateModules` defaults to `false`.

`ProjectParser` then:

- skips a placeholder as a source node
- skips an edge whose source or target is a placeholder
- still walks the placeholder's dependencies when `showTransitiveDependencies` is true

It does not add an edge from the original source to the concrete module behind the placeholder. With `showTransitiveDependencies` set to `false`, a root whose only direct dependency is a placeholder contributes no edge.

`NestedSubgraphBuilder` and `FlatSubgraphBuilder` group by path segments of the modules that remain. Placeholder names stay as cluster labels.

Projects that have a build script are unchanged, so a graph whose intermediate folders are real modules stays the same. `:sample:container` in this repo is already only a subgraph label, because nothing depends on it and isolated modules are off.

Set `includeEmptyIntermediateModules` to `true` to keep the previous nodes and edges.
