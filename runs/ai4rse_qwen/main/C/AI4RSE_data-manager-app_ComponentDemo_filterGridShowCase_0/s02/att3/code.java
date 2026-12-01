private Div filterGridShowCase() {
    var personDataBackend = new PseudoDataBackend<>(examples, personFilter -> (personFilter::test));
    var lazyConfiguration = FilterGridConfigurations.lazy(
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            var offset = query.getOffset();
            var limit = query.getLimit();
            return personDataBackend.fetch(offset, limit, filter);
        },
        query -> {
            var filter = query.getFilter().orElse(new SimplePersonFilter(""));
            return personDataBackend.count(filter);
        }
    );

    var personGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, 
        lazyConfiguration, "Persons");
    personGrid.addFilterUpdateListener(
        event -> log.info("Changed filter to " + event.getUpdatedFilter()));
    personGrid.setSecondaryActionGroup(new Button("Edit"), new Button("Delete"));
    personGrid.itemDisplayLabel("person");

    var contactGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, 
        lazyConfiguration, "Contacts");

    var nameContainsFilterTerm = (Person person, SimplePersonFilter filter) -> filter.test(person);
    var inMemoryConfiguration = FilterGridConfigurations.inMemory(examples, nameContainsFilterTerm);
    var inMemoryPersonGrid = createConfiguredGrid(Person.class, SimplePersonFilter.class, 
        inMemoryConfiguration, "In Memory Persons");

    var tabSheet = new FilterGridTabSheet();
    var filterTab = new FilterGridTab<>("Persons", personGrid);
    var filterTabContacts = new FilterGridTab<>("Contacts", contactGrid);
    var filterTabInMemoryPerson = new FilterGridTab<>("In Memory Persons", inMemoryPersonGrid);

    tabSheet.addTab(filterTab);
    tabSheet.addTab(filterTabContacts);
    tabSheet.addTab(filterTabInMemoryPerson);

    TabAction<FilterGridTab<Person>, Person> featureAction = tab -> 
        log.info("feature for tab: " + tab);
    TabAction<FilterGridTab<Person>, Person> primaryAction = tab -> 
        log.info("primary action for tab: " + tab);

    tabSheet.addFeatureAction(filterTab, featureAction);
    tabSheet.addFeatureAction(filterTabInMemoryPerson, featureAction);
    tabSheet.addFeatureAction(filterTab, featureAction);

    tabSheet.addPrimaryAction(filterTab, primaryAction);
    tabSheet.addPrimaryAction(filterTabInMemoryPerson, primaryAction);
    tabSheet.addPrimaryAction(filterTab, primaryAction);

    return new Div(tabSheet);
}

private <T, F> FilterGrid<T, F> createConfiguredGrid(
        Class<T> itemClass, 
        Class<F> filterClass, 
        FilterGridConfigurations.FilterGridConfiguration<T, F> configuration, 
        String tabName) {
    
    var grid = new Grid<T>();
    grid.addColumn((ValueProvider<T, String>) Person::firstName)
        .setHeader("First Name").setKey("firstName");
    grid.addColumn((ValueProvider<T, String>) Person::lastName)
        .setHeader("Last Name").setKey("lastName");
    grid.addColumn((ValueProvider<T, Integer>) Person::age)
        .setHeader("Age").setKey("age");

    return FilterGrid.create(
        itemClass,
        filterClass,
        configuration.applyConfiguration(grid),
        () -> (F) new SimplePersonFilter(""),
        (searchTerm, filter) -> (F) new SimplePersonFilter(searchTerm)
    );
}