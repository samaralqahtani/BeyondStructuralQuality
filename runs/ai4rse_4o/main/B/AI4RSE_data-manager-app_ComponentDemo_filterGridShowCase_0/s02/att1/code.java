private Div filterGridShowCase() {
    var personDataBackend = createPersonDataBackend();
    var lazyConfiguration = createLazyConfiguration(personDataBackend);
    var contactInMemoryConfiguration = createInMemoryConfiguration();

    var personGrid = createFilterGrid("Persons", lazyConfiguration, personDataBackend);
    var contactGrid = createFilterGrid("Contacts", lazyConfiguration, personDataBackend);
    var inMemoryPersonGrid = createInMemoryFilterGrid("In Memory Persons", contactInMemoryConfiguration);

    var tabSheet = createTabSheet(personGrid, contactGrid, inMemoryPersonGrid);

    return new Div(tabSheet);
}

private PseudoDataBackend<Person, SimplePersonFilter> createPersonDataBackend() {
    return new PseudoDataBackend<>(examples, personFilter -> personFilter::test);
}

private FilterGridConfigurations.Lazy<Person, SimplePersonFilter> createLazyConfiguration(
        PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    FetchCallback<Person, SimplePersonFilter> fetchCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.fetch(query.getOffset(), query.getLimit(), filter);
    };

    CountCallback<Person, SimplePersonFilter> countCallback = query -> {
        var filter = query.getFilter().orElse(new SimplePersonFilter(""));
        return personDataBackend.count(filter);
    };

    return FilterGridConfigurations.lazy(fetchCallback, countCallback);
}

private FilterGridConfigurations.InMemory<Person, SimplePersonFilter> createInMemoryConfiguration() {
    FilterTester<Person, SimplePersonFilter> nameContainsFilterTerm = (person, filter) -> filter.test(person);
    return FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
}

private FilterGridTab<Person> createFilterGrid(String tabName,
                                               FilterGridConfigurations.Lazy<Person, SimplePersonFilter> configuration,
                                               PseudoDataBackend<Person, SimplePersonFilter> personDataBackend) {
    var grid = createGrid();
    var filterGrid = FilterGrid.create(
            Person.class,
            SimplePersonFilter.class,
            configuration.applyConfiguration(grid),
            SimplePersonFilter::new,
            SimplePersonFilter::new
    );

    filterGrid.addFilterUpdateListener(event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    filterGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    filterGrid.itemDisplayLabel("person");

    return new FilterGridTab<>(tabName, filterGrid);
}

private FilterGridTab<Person> createInMemoryFilterGrid(String tabName,
                                                       FilterGridConfigurations.InMemory<Person, SimplePersonFilter> configuration) {
    var grid = createGrid();
    var filterGrid = FilterGrid.create(
            Person.class,
            SimplePersonFilter.class,
            configuration.applyConfiguration(grid),
            SimplePersonFilter::new,
            SimplePersonFilter::new
    );

    return new FilterGridTab<>(tabName, filterGrid);
}

private Grid<Person> createGrid() {
    var grid = new Grid<Person>();
    grid.addColumn(Person::firstName).setHeader("First Name").setKey("firstName");
    grid.addColumn(Person::lastName).setHeader("Last Name").setKey("lastName");
    grid.addColumn(Person::age).setHeader("Age").setKey("age");
    return grid;
}

private FilterGridTabSheet createTabSheet(FilterGridTab<Person>... tabs) {
    var tabSheet = new FilterGridTabSheet();
    for (var tab : tabs) {
        tabSheet.addTab(tab);
    }

    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> log.info("primary action for tab: " + tab);

    for (var tab : tabs) {
        tabSheet.addFeatureAction(tab, featureAction);
        tabSheet.addPrimaryAction(tab, primaryAction);
    }

    return tabSheet;
}