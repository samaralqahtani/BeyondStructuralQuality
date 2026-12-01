public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project project = getProject();
    File cacheFile = initializeCacheFile(project);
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
        File cacheFile = new File(project.getBaseDir(), filename);
        project.addBuildListener(this);
        return cacheFile;
    } else {
        setDelayUpdate(false);
        return new File(filename);
    }
}

private void processConfigParameters() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext(); ) {
        Parameter parameter = (Parameter) itConfig.next();
        if (parameter.getName().indexOf('.') > 0) { // Using indexOf for Java 1.4 compatibility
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
    String algoValue = algoName.getValue();
    if ("hashvalue".equals(algoValue)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(algoValue)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(algoValue)) {
        return new ChecksumAlgorithm();
    } else {
        throw new BuildException("Unknown algorithm name: " + algoValue);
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
    String cacheValue = cacheName.getValue();
    if ("propertyfile".equals(cacheValue)) {
        return new PropertiesfileCache();
    } else {
        throw new BuildException("Unknown cache name: " + cacheValue);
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
    String compValue = compName.getValue();
    if ("equal".equals(compValue)) {
        return new EqualComparator();
    } else if ("rule".equals(compValue)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    } else {
        throw new BuildException("Unknown comparator name: " + compValue);
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext(); ) {
        Parameter parameter = (Parameter) itSpecial.next();
        useParameter(parameter);
    }
    specialParameter = new Vector();
}