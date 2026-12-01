public void configure() {
    //
    // -----  The "Singleton"  -----
    //
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    setupCacheFileAndDefaults();
    processConfigurationParameters();
    initializeAlgorithm();
    initializeCache();
    initializeComparator();
    processSpecialParameters();
}

private void setupCacheFileAndDefaults() {
    Project p = getProject();
    String filename = "cache.properties";
    File cachefile = null;
    
    if (p != null) {
        // normal use inside Ant
        cachefile = new File(p.getBaseDir(), filename);
        // set self as a BuildListener to delay cachefile saves
        getProject().addBuildListener(this);
    } else {
        // no reference to project - e.g. during normal JUnit tests
        cachefile = new File(filename);
        setDelayUpdate(false);
    }
    
    defaultCache = new PropertiesfileCache(cachefile);
    defaultAlgorithm = new DigestAlgorithm();
    defaultComparator = new EqualComparator();
}

private void processConfigurationParameters() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext();) {
        Parameter par = (Parameter) itConfig.next();
        if (par.getName().indexOf(".") > 0) {
            // this is a *.* parameter for later use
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
        algorithm = (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        algorithm = defaultAlgorithm;
    }
}

private Algorithm createAlgorithmByName(String name) {
    switch (name) {
        case "hashvalue":
            return new HashvalueAlgorithm();
        case "digest":
            return new DigestAlgorithm();
        case "checksum":
            return new ChecksumAlgorithm();
        default:
            return defaultAlgorithm;
    }
}

private void initializeCache() {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            cache = new PropertiesfileCache();
        } else {
            cache = defaultCache;
        }
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = defaultCache;
    }
}

private void initializeComparator() {
    if (compName != null) {
        if ("equal".equals(compName.getValue())) {
            comparator = new EqualComparator();
        } else if ("rule".equals(compName.getValue())) {
            throw new BuildException("RuleBasedCollator not yet supported.");
        } else {
            comparator = defaultComparator;
        }
    } else if (comparatorClass != null) {
        comparator = (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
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