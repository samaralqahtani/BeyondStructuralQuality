public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project project = getProject();
    File cacheFile = initializeCacheFile(project);
    initializeDefaults(cacheFile);

    processConfigParameters();
    algorithm = resolveAlgorithm();
    cache = resolveCache();
    comparator = resolveComparator();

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

private void initializeDefaults(File cacheFile) {
    cache = new PropertiesfileCache(cacheFile);
    algorithm = new DigestAlgorithm();
    comparator = new EqualComparator();
}

private void processConfigParameters() {
    for (Iterator it = configParameter.iterator(); it.hasNext();) {
        Parameter param = (Parameter) it.next();
        if (param.getName().indexOf('.') > 0) {
            specialParameter.add(param);
        } else {
            useParameter(param);
        }
    }
    configParameter = new Vector();
}

private Algorithm resolveAlgorithm() {
    if (algoName != null) {
        return createAlgorithmByName(algoName.getValue());
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        return new DigestAlgorithm();
    }
}

private Algorithm createAlgorithmByName(String name) {
    if ("hashvalue".equals(name)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(name)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(name)) {
        return new ChecksumAlgorithm();
    } else {
        throw new BuildException("Unknown algorithm name: " + name);
    }
}

private Cache resolveCache() {
    if (cacheName != null) {
        return createCacheByName(cacheName.getValue());
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        return new PropertiesfileCache();
    }
}

private Cache createCacheByName(String name) {
    if ("propertyfile".equals(name)) {
        return new PropertiesfileCache();
    }
    throw new BuildException("Unknown cache name: " + name);
}

private Comparator resolveComparator() {
    if (compName != null) {
        return createComparatorByName(compName.getValue());
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        return new EqualComparator();
    }
}

private Comparator createComparatorByName(String name) {
    if ("equal".equals(name)) {
        return new EqualComparator();
    } else if ("rule".equals(name)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    } else {
        throw new BuildException("Unknown comparator name: " + name);
    }
}

private void processSpecialParameters() {
    for (Iterator it = specialParameter.iterator(); it.hasNext();) {
        Parameter param = (Parameter) it.next();
        useParameter(param);
    }
    specialParameter = new Vector();
}