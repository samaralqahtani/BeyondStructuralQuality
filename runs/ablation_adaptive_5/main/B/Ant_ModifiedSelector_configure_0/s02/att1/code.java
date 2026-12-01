public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project project = getProject();
    Cache defaultCache = createDefaultCache(project);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    processConfigurationParameters();

    algorithm = createAlgorithm(defaultAlgorithm);
    cache = createCache(defaultCache);
    comparator = createComparator(defaultComparator);

    processSpecialParameters();
}

private Cache createDefaultCache(Project project) {
    String filename = "cache.properties";
    File cacheFile;

    if (project == null) {
        cacheFile = new File(filename);
        setDelayUpdate(false);
    } else {
        cacheFile = new File(project.getBaseDir(), filename);
        project.addBuildListener(this);
    }

    return new PropertiesfileCache(cacheFile);
}

private void processConfigurationParameters() {
    for (Iterator iterator = configParameter.iterator(); iterator.hasNext();) {
        Parameter parameter = (Parameter) iterator.next();

        if (isSpecialParameter(parameter)) {
            specialParameter.add(parameter);
        } else {
            useParameter(parameter);
        }
    }

    configParameter = new Vector();
}

private boolean isSpecialParameter(Parameter parameter) {
    return parameter.getName().indexOf(".") > 0;
}

private void processSpecialParameters() {
    for (Iterator iterator = specialParameter.iterator(); iterator.hasNext();) {
        useParameter((Parameter) iterator.next());
    }

    specialParameter = new Vector();
}

private Algorithm createAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return createNamedAlgorithm(algoName.getValue());
    }

    if (algorithmClass != null) {
        return (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class);
    }

    return defaultAlgorithm;
}

private Algorithm createNamedAlgorithm(String name) {
    if ("hashvalue".equals(name)) {
        return new HashvalueAlgorithm();
    }
    if ("digest".equals(name)) {
        return new DigestAlgorithm();
    }
    if ("checksum".equals(name)) {
        return new ChecksumAlgorithm();
    }

    return null;
}

private Cache createCache(Cache defaultCache) {
    if (cacheName != null) {
        return createNamedCache(cacheName.getValue());
    }

    if (cacheClass != null) {
        return (Cache) loadClass(
            cacheClass,
            "is not a Cache.",
            Cache.class);
    }

    return defaultCache;
}

private Cache createNamedCache(String name) {
    if ("propertyfile".equals(name)) {
        return new PropertiesfileCache();
    }

    return null;
}

private Comparator createComparator(Comparator defaultComparator) {
    if (compName != null) {
        return createNamedComparator(compName.getValue());
    }

    if (comparatorClass != null) {
        return (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class);
    }

    return defaultComparator;
}

private Comparator createNamedComparator(String name) {
    if ("equal".equals(name)) {
        return new EqualComparator();
    }
    if ("rule".equals(name)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    }

    return null;
}