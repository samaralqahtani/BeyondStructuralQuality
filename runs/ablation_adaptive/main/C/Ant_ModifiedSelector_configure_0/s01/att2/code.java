public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    String filename = "cache.properties";
    File cachefile = getCachefile(p, filename);
    addBuildListenerIfProjectExists(p);

    Cache defaultCache = new PropertiesfileCache(cachefile);
    Algorithm defaultAlgorithm = new DigestAlgorithm();
    Comparator defaultComparator = new EqualComparator();

    processConfigParameters();
    configParameter = new Vector();

    algorithm = getAlgorithm(defaultAlgorithm);
    cache = getCache(defaultCache);
    comparator = getComparator(defaultComparator);

    processSpecialParameters();
    specialParameter = new Vector();
}

private File getCachefile(Project p, String filename) {
    if (p != null) {
        return new File(p.getBaseDir(), filename);
    } else {
        setDelayUpdate(false);
        return new File(filename);
    }
}

private void addBuildListenerIfProjectExists(Project p) {
    if (p != null) {
        getProject().addBuildListener(this);
    }
}

private void processConfigParameters() {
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
        return getAlgorithmByName(algoName.getValue());
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        return defaultAlgorithm;
    }
}

private Algorithm getAlgorithmByName(String algoName) {
    if ("hashvalue".equals(algoName)) {
        return new HashvalueAlgorithm();
    } else if ("digest".equals(algoName)) {
        return new DigestAlgorithm();
    } else if ("checksum".equals(algoName)) {
        return new ChecksumAlgorithm();
    } else {
        return null;
    }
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
        return getComparatorByName(compName.getValue());
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        return defaultComparator;
    }
}

private Comparator getComparatorByName(String compName) {
    if ("equal".equals(compName)) {
        return new EqualComparator();
    } else if ("rule".equals(compName)) {
        throw new BuildException("RuleBasedCollator not yet supported.");
    } else {
        return null;
    }
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
}