public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    File cachefile = getCachefile(p);
    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    setMainAttributes();
    configParameter = new Vector();

    algorithm = getAlgorithm(algoName, algorithmClass, defaultAlgorithm);
    cache = getCache(cacheName, cacheClass, defaultCache);
    comparator = getComparator(compName, comparatorClass, defaultComparator);

    setSpecialAttributes();
    specialParameter = new Vector();
}

private File getCachefile(Project p) {
    String filename = "cache.properties";
    File cachefile;
    if (p != null) {
        cachefile = new File(p.getBaseDir(), filename);
        getProject().addBuildListener(this);
    } else {
        cachefile = new File(filename);
        setDelayUpdate(false);
    }
    return cachefile;
}

private void setMainAttributes() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext();) {
        Parameter par = (Parameter) itConfig.next();
        if (par.getName().indexOf(".") > 0) {
            specialParameter.add(par);
        } else {
            useParameter(par);
        }
    }
}

private Algorithm getAlgorithm(AlgorithmName algoName, String algorithmClass, Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return getAlgorithmByName(algoName);
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        return defaultAlgorithm;
    }
}

private Algorithm getAlgorithmByName(AlgorithmName algoName) {
    switch (algoName.getValue()) {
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

private Cache getCache(CacheName cacheName, String cacheClass, Cache defaultCache) {
    if (cacheName != null && "propertyfile".equals(cacheName.getValue())) {
        return new PropertiesfileCache();
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        return defaultCache;
    }
}

private Comparator getComparator(ComparatorName compName, String comparatorClass, Comparator defaultComparator) {
    if (compName != null) {
        return getComparatorByName(compName);
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        return defaultComparator;
    }
}

private Comparator getComparatorByName(ComparatorName compName) {
    if ("equal".equals(compName.getValue())) {
        return new EqualComparator();
    } else if ("rule".equals(compName.getValue())) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    } else {
        return null;
    }
}

private void setSpecialAttributes() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
}