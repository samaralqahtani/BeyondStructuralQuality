public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    String filename = "cache.properties";
    File cachefile = getCachefile(p, filename);
    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    setMainAttributes();
    configParameter = new Vector();

    algorithm = getAlgorithm(defaultAlgorithm);
    cache = getCache(defaultCache);
    comparator = getComparator(defaultComparator);

    setSpecialAttributes();
    specialParameter = new Vector();
}

private File getCachefile(Project p, String filename) {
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

private Algorithm getAlgorithm(Algorithm defaultAlgorithm) {
    if (algoName != null) {
        return getAlgorithmByName();
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        return defaultAlgorithm;
    }
}

private Algorithm getAlgorithmByName() {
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

private Cache getCache(Cache defaultCache) {
    if (cacheName != null && "propertyfile".equals(cacheName.getValue())) {
        return new PropertiesfileCache();
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        return defaultCache;
    }
}

private Comparator getComparator(Comparator defaultComparator) {
    if (compName != null) {
        return getComparatorByName();
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        return defaultComparator;
    }
}

private Comparator getComparatorByName() {
    String value = compName.getValue();
    if ("equal".equals(value)) {
        return new EqualComparator();
    } else if ("rule".equals(value)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    }
    return null;
}

private void setSpecialAttributes() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
}