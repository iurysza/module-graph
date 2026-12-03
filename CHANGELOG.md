# Changelog

## [0.16.0](https://github.com/iurysza/module-graph/compare/v0.15.0...v0.16.0) (2026-12-03)


### Features

* elide empty intermediate modules from the graph ([#109](https://github.com/iurysza/module-graph/issues/109)) ([8f4f3c3](https://github.com/iurysza/module-graph/commit/8f4f3c3ecf31cb9a82d4867fa37e2679120fbb3f)), closes [#107](https://github.com/iurysza/module-graph/issues/107)

## [0.15.0](https://github.com/iurysza/module-graph/compare/v0.14.1...v0.15.0) (2026-09-07)


### Features

* showTransitiveDependencies for direct-deps-only graphs ([#69](https://github.com/iurysza/module-graph/issues/69)) ([#80](https://github.com/iurysza/module-graph/issues/80)) ([06c9845](https://github.com/iurysza/module-graph/commit/06c9845c936c0b29d93cb3ff595da39d74dc4173))


### Bug Fixes

* avoid overlapping outputs from projectDirectory ([#72](https://github.com/iurysza/module-graph/issues/72)) ([#78](https://github.com/iurysza/module-graph/issues/78)) ([66d8dea](https://github.com/iurysza/module-graph/commit/66d8dea3ead8f7ea50829b05f86bea6dfbd464c5))
* clear ModuleGraphPlugin.apply LongMethod for release CI ([#81](https://github.com/iurysza/module-graph/issues/81)) ([129fca6](https://github.com/iurysza/module-graph/commit/129fca68d8dd021eef5d018a70e39a874dded43f))
* harden VERSION against release-please marker leaks ([#76](https://github.com/iurysza/module-graph/issues/76)) ([39b6914](https://github.com/iurysza/module-graph/commit/39b6914ebad38b5fcc75516af5a90a03a988a859))
* skip primary graph for graph-only configs ([#70](https://github.com/iurysza/module-graph/issues/70)) ([#79](https://github.com/iurysza/module-graph/issues/79)) ([f4f90ae](https://github.com/iurysza/module-graph/commit/f4f90ae45bbe532f3d88fec478189c555addbb63))

## [0.14.1](https://github.com/iurysza/module-graph/compare/v0.14.0...v0.14.1) (2026-09-07)


### Bug Fixes

* keep release-please marker out of VERSION value ([e9e70ab](https://github.com/iurysza/module-graph/commit/e9e70abff334ed258fc7626fe392deb3a5d6b07d))
