public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    setDefaultValues();
    setMainAttributes();
    setSpecialAttributes();
}

private void setDefaultValues() {
    Project p = getProject();
    String filename = "cache.properties";
    File cachefile = (p != null) ? new File(p.getBaseDir(), filename) : new File(filename);

    if (p != null) {
        getProject().addBuildListener(this);
    } else {
        setDelayUpdate(false);
    }

    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    setAlgorithm(defaultAlgorithm);
    setCache(defaultCache);
    setComparator(defaultComparator);
}

private void setMainAttributes() {
    for (Parameter par : configParameter) {
        if (par.getName().indexOf(".") > 0) {
            specialParameter.add(par);
        } else {
            useParameter(par);
        }
    }
    configParameter = new Vector<>();
}

private void setSpecialAttributes() {
    for (Parameter par : specialParameter) {
        useParameter(par);
    }
    specialParameter = new Vector<>();
}

private void setAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        algorithm = getAlgorithmByName(algoName.getValue());
    } else if (algorithmClass != null) {
        algorithm = (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        algorithm = defaultAlgorithm;
    }
}

private void setCache(Cache defaultCache) {
    if (cacheName != null && "propertyfile".equals(cacheName.getValue())) {
        cache = new PropertiesfileCache();
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = defaultCache;
    }
}

private void setComparator(Comparator defaultComparator) {
    if (compName != null) {
        comparator = getComparatorByName(compName.getValue());
    } else if (comparatorClass != null) {
        comparator = (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        comparator = defaultComparator;
    }
}

private Algorithm getAlgorithmByName(String name) {
    switch (name) {
        case "hashvalue":
            return new HashvalueAlgorithm();
        case "digest":
            return new DigestAlgorithm();
        case "checksum":
            return new ChecksumAlgorithm();
        default:
            return null;
    }
}

private Comparator getComparatorByName(String name) {
    if ("equal".equals(name)) {
        return new EqualComparator();
    } else if ("rule".equals(name)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    }
    return null;
}