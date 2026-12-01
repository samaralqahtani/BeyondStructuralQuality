public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Cache defaultCache = createDefaultCache();
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    separateParameters();

    algorithm = createAlgorithm(defaultAlgorithm);
    cache = createCache(defaultCache);
    comparator = createComparator(defaultComparator);

    applySpecialParameters();
}

private Cache createDefaultCache() {
    Project project = getProject();
    File cacheFile;

    if (project == null) {
        cacheFile = new File("cache.properties");
        setDelayUpdate(false);
    } else {
        cacheFile = new File(project.getBaseDir(), "cache.properties");
        project.addBuildListener(this);
    }

    return new PropertiesfileCache(cacheFile);
}

private void separateParameters() {
    for (Iterator iterator = configParameter.iterator(); iterator.hasNext();) {
        Parameter parameter = (Parameter) iterator.next();

        if (parameter.getName().indexOf('.') > 0) {
            specialParameter.add(parameter);
        } else {
            useParameter(parameter);
        }
    }

    configParameter = new Vector();
}

private Algorithm createAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return createNamedAlgorithm(algoName.getValue());
    }

    if (algorithmClass != null) {
        return (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class
        );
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

    return algorithm;
}

private Cache createCache(Cache defaultCache) {
    if (cacheName != null) {
        return createNamedCache(cacheName.getValue());
    }

    if (cacheClass != null) {
        return (Cache) loadClass(
            cacheClass,
            "is not a Cache.",
            Cache.class
        );
    }

    return defaultCache;
}

private Cache createNamedCache(String name) {
    if ("propertyfile".equals(name)) {
        return new PropertiesfileCache();
    }

    return cache;
}

private Comparator createComparator(Comparator defaultComparator) {
    if (compName != null) {
        return createNamedComparator(compName.getValue());
    }

    if (comparatorClass != null) {
        return (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class
        );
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

    return comparator;
}

private void applySpecialParameters() {
    for (Iterator iterator = specialParameter.iterator(); iterator.hasNext();) {
        useParameter((Parameter) iterator.next());
    }

    specialParameter = new Vector();
}