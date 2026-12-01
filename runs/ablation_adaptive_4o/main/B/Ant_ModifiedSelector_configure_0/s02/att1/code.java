public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project project = getProject();
    File cacheFile = initializeCacheFile(project);
    initializeBuildListener(project);

    Cache defaultCache = new PropertiesfileCache(cacheFile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    processConfigParameters();
    algorithm = resolveAlgorithm(defaultAlgorithm);
    cache = resolveCache(defaultCache);
    comparator = resolveComparator(defaultComparator);

    processSpecialParameters();
}

private File initializeCacheFile(Project project) {
    String filename = "cache.properties";
    if (project != null) {
        return new File(project.getBaseDir(), filename);
    } else {
        setDelayUpdate(false);
        return new File(filename);
    }
}

private void initializeBuildListener(Project project) {
    if (project != null) {
        project.addBuildListener(this);
    }
}

private void processConfigParameters() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext();) {
        Parameter parameter = (Parameter) itConfig.next();
        if (parameter.getName().contains(".")) {
            specialParameter.add(parameter);
        } else {
            useParameter(parameter);
        }
    }
    configParameter = new Vector();
}

private Algorithm resolveAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return createAlgorithmFromName();
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        return defaultAlgorithm;
    }
}

private Algorithm createAlgorithmFromName() {
    switch (algoName.getValue()) {
        case "hashvalue":
            return new HashvalueAlgorithm();
        case "digest":
            return new DigestAlgorithm();
        case "checksum":
            return new ChecksumAlgorithm();
        default:
            throw new BuildException("Unknown algorithm name: " + algoName.getValue());
    }
}

private Cache resolveCache(Cache defaultCache) {
    if (cacheName != null) {
        return createCacheFromName();
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        return defaultCache;
    }
}

private Cache createCacheFromName() {
    if ("propertyfile".equals(cacheName.getValue())) {
        return new PropertiesfileCache();
    } else {
        throw new BuildException("Unknown cache name: " + cacheName.getValue());
    }
}

private Comparator resolveComparator(Comparator defaultComparator) {
    if (compName != null) {
        return createComparatorFromName();
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        return defaultComparator;
    }
}

private Comparator createComparatorFromName() {
    switch (compName.getValue()) {
        case "equal":
            return new EqualComparator();
        case "rule":
            throw new BuildException("RuleBasedCollator not yet supported.");
        default:
            throw new BuildException("Unknown comparator name: " + compName.getValue());
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter parameter = (Parameter) itSpecial.next();
        useParameter(parameter);
    }
    specialParameter = new Vector();
}