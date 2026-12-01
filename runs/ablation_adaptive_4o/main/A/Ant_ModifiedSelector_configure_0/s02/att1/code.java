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
    }
    setDelayUpdate(false);
    return new File(filename);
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
        switch (algoName.getValue()) {
            case "hashvalue":
                return new HashvalueAlgorithm();
            case "digest":
                return new DigestAlgorithm();
            case "checksum":
                return new ChecksumAlgorithm();
            default:
                throw new IllegalArgumentException("Unknown algorithm name: " + algoName.getValue());
        }
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    }
    return defaultAlgorithm;
}

private Cache resolveCache(Cache defaultCache) {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            return new PropertiesfileCache();
        }
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    }
    return defaultCache;
}

private Comparator resolveComparator(Comparator defaultComparator) {
    if (compName != null) {
        switch (compName.getValue()) {
            case "equal":
                return new EqualComparator();
            case "rule":
                throw new BuildException("RuleBasedCollator not yet supported.");
            default:
                throw new IllegalArgumentException("Unknown comparator name: " + compName.getValue());
        }
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    }
    return defaultComparator;
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter parameter = (Parameter) itSpecial.next();
        useParameter(parameter);
    }
    specialParameter = new Vector();
}