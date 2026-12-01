public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    setupDefaults();
    processParameters();
    initializeAlgorithm();
    initializeCache();
    initializeComparator();
    processSpecialParameters();
}

private void setupDefaults() {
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
    
    addParam("default.cache", defaultCache);
    addParam("default.algorithm", defaultAlgorithm);
    addParam("default.comparator", defaultComparator);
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

private void initializeAlgorithm() {
    if (algoName != null) {
        algorithm = createAlgorithmByName(algoName.getValue());
    } else if (algorithmClass != null) {
        algorithm = (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class);
    } else {
        algorithm = (Algorithm) getParam("default.algorithm");
    }
}

private Algorithm createAlgorithmByName(String name) {
    if ("hashvalue".equals(name)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(name)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(name)) {
        return new ChecksumAlgorithm();
    }
    return null;
}

private void initializeCache() {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            cache = new PropertiesfileCache();
        }
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = (Cache) getParam("default.cache");
    }
}

private void initializeComparator() {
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
        comparator = (Comparator) getParam("default.comparator");
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
    specialParameter = new Vector();
}