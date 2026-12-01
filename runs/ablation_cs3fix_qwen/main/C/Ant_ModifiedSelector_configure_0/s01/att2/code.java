public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    String filename = "cache.properties";
    File cachefile = null;
    if (p != null) {
        cachefile = new File(p.getBaseDir(), filename);
        getProject().addBuildListener(this);
    } else {
        cachefile = new File(filename);
        setDelayUpdate(false);
    }
    
    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    processMainParameters(defaultAlgorithm, defaultCache, defaultComparator);
    initializeComponents(defaultAlgorithm, defaultCache, defaultComparator);
    processSpecialParameters();
}

private void processMainParameters(Algorithm defaultAlgorithm, Cache defaultCache, Comparator defaultComparator) {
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

private void initializeComponents(Algorithm defaultAlgorithm, Cache defaultCache, Comparator defaultComparator) {
    initializeAlgorithm(defaultAlgorithm);
    initializeCache(defaultCache);
    initializeComparator(defaultComparator);
}

private void initializeAlgorithm(Algorithm defaultAlgorithm) {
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
    String algoValue = algoName.getValue();
    if ("hashvalue".equals(algoValue)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(algoValue)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(algoValue)) {
        return new ChecksumAlgorithm();
    }
    return null;
}

private void initializeCache(Cache defaultCache) {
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

private void initializeComparator(Comparator defaultComparator) {
    if (compName != null) {
        if ("equal".equals(compName.getValue())) {
            comparator = new EqualComparator();
        } else if ("rule".equals(compName.getValue())) {
            throw new BuildException("RuleBasedCollator not yet supported.");
        }
    } else if (comparatorClass != null) {
        comparator = (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class);
    } else {
        comparator = defaultComparator;
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
    specialParameter = new Vector();
}