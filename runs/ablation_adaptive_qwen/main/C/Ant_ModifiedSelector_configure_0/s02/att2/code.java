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

    processMainParameters();
    algorithm = createAlgorithm(defaultAlgorithm);
    cache = createCache(defaultCache);
    comparator = createComparator(defaultComparator);
    processSpecialParameters();
}

private void processMainParameters() {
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
        String value = algoName.getValue();
        if ("hashvalue".equals(value)) {
            return new HashvalueAlgorithm();
        } else if ("digest".equals(value)) {
            return new DigestAlgorithm();
        } else if ("checksum".equals(value)) {
            return new ChecksumAlgorithm();
        }
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(
            algorithmClass,
            "is not an Algorithm.",
            Algorithm.class);
    }
    return defaultAlgorithm;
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
        String value = compName.getValue();
        if ("equal".equals(value)) {
            return new EqualComparator();
        } else if ("rule".equals(value)) {
            throw new BuildException("RuleBasedCollator not yet supported.");
        }
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(
            comparatorClass,
            "is not a Comparator.",
            Comparator.class);
    }
    return defaultComparator;
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
    specialParameter = new Vector();
}