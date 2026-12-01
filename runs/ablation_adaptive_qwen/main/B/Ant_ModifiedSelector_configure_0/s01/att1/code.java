public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    setupCacheFileAndBuildListener(p);
    
    Cache defaultCache = createDefaultCache(p);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    processConfigurationParameters();
    
    algorithm = createAlgorithm(defaultAlgorithm);
    cache = createCache(defaultCache);
    comparator = createComparator(defaultComparator);
    
    processSpecialParameters();
}

private void setupCacheFileAndBuildListener(Project p) {
    String filename = "cache.properties";
    if (p != null) {
        getProject().addBuildListener(this);
    } else {
        setDelayUpdate(false);
    }
}

private Cache createDefaultCache(Project p) {
    String filename = "cache.properties";
    File cachefile = (p != null) 
        ? new File(p.getBaseDir(), filename)
        : new File(filename);
    return new PropertiesfileCache(cachefile);
}

private void processConfigurationParameters() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext();) {
        Parameter par = (Parameter) itConfig.next();
        if (par.getName().indexOf(".") > 0) {
            specialParameter.add(par);
        } else {
            useParameter(par);
        }
    }
    configParameter = new Vector();
}

private Algorithm createAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return createAlgorithmByName();
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class);
    } else {
        return defaultAlgorithm;
    }
}

private Algorithm createAlgorithmByName() {
    String value = algoName.getValue();
    if ("hashvalue".equals(value)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(value)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(value)) {
        return new ChecksumAlgorithm();
    }
    return null;
}

private Cache createCache(Cache defaultCache) {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            return new PropertiesfileCache();
        }
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    }
    return defaultCache;
}

private Comparator createComparator(Comparator defaultComparator) {
    if (compName != null) {
        return createComparatorByName();
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class);
    } else {
        return defaultComparator;
    }
}

private Comparator createComparatorByName() {
    if ("equal".equals(compName.getValue())) {
        return new EqualComparator();
    } else if ("rule".equals(compName.getValue())) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    }
    return null;
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
    specialParameter = new Vector();
}