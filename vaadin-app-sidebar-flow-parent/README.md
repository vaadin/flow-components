# App Sidebar component for Vaadin Flow

This project is the Component wrapper implementation of [`<vaadin-app-sidebar>`](https://github.com/vaadin/web-components/tree/main/packages/app-sidebar)
element for use from the server side with [Vaadin Flow](https://github.com/vaadin/flow).

App Sidebar is experimental. Its API may change in minor versions. To use it, enable the
`com.vaadin.experimental.appSidebarComponent` feature flag.

## Using the component in a Flow application

To use the component in an application using maven,
add the following dependency to your `pom.xml`:
```
<dependency>
    <groupId>com.vaadin</groupId>
    <artifactId>vaadin-app-sidebar-flow</artifactId>
    <version>${component.version}</version>
</dependency>
```

Enable the feature flag by adding a `src/main/resources/vaadin-featureflags.properties` file
with the following content:
```
com.vaadin.experimental.appSidebarComponent=true
```

## License

Apache License 2.0
