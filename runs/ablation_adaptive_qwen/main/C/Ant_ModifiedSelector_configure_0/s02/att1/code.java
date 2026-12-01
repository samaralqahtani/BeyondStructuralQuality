public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    CacheDefaults defaults = setupDefaults(p);
    
    if (p != null) {
        p.addBuildListener(this);
    } else {
        setDelayUpdate(false);
    }

    processParameters();
    setupAlgorithm(defaults.defaultAlgorithm);
    setupCache(defaults.defaultCache);
    setupComparator(defaults.defaultComparator);
    processSpecialParameters();
}

private static class CacheDefaults {
    final Cache defaultCache;
    final Algorithm defaultAlgorithm;
    final Comparator defaultComparator;
    
    CacheDefaults(Cache cache, Algorithm algorithm, Comparator comparator) {
        this.defaultCache = cache;
        this.defaultAlgorithm = algorithm;
        this.defaultComparator = comparator;
    }
}

private CacheDefaults setupDefaults(Project p) {
    String filename = "cache.properties";
    File cachefile = (p != null) 
        ? new File(p.getBaseDir(), filename)
        : new File(filename);
        
    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();
    
    return new CacheDefaults(defaultCache, defaultAlgorithm, defaultComparator);
}

private void processParameters() {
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

private void setupAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        algorithm = createAlgorithmByName();
    } else if (algorithmClass != null) {
        algorithm = (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class);
    } else {
        algorithm = defaultAlgorithm;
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

private void setupCache(Cache defaultCache) {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            cache = new PropertiesfileCache();
        }
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = defaultCache;
    }
}

private void setupComparator(Comparator defaultComparator) {
    if (compName != null) {
        setupComparatorByName();
    } else if (comparatorClass != null) {
        comparator = (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class);
    } else {
        comparator = defaultComparator;
    }
}

private void setupComparatorByName() {
    String value = compName.getValue();
    if ("equal".equals(value)) {
        comparator = new EqualComparator();
    } else if ("rule".equals(value)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
    specialParameter = new Vector();
}