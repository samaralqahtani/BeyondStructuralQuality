public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    Project p = getProject();
    File cachefile = getCachefile(p);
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

private File getCachefile(Project p) {
    String filename = "cache.properties";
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
        String algoNameValue = algoName.getValue();
        if ("hashvalue".equals(algoNameValue)) {
            return new HashvalueAlgorithm();
        } else if ("digest".equals(algoNameValue)) {
            return new DigestAlgorithm();
        } else if ("checksum".equals(algoNameValue)) {
            return new ChecksumAlgorithm();
        }
    } else if (algorithmClass != null) {
        return (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    }
    return defaultAlgorithm;
}

private Cache getCache(Cache defaultCache) {
    if (cacheName != null && "propertyfile".equals(cacheName.getValue())) {
        return new PropertiesfileCache();
    } else if (cacheClass != null) {
        return (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    }
    return defaultCache;
}

private Comparator getComparator(Comparator defaultComparator) {
    if (compName != null) {
        String compNameValue = compName.getValue();
        if ("equal".equals(compNameValue)) {
            return new EqualComparator();
        } else if ("rule".equals(compNameValue)) {
            throw new BuildException("RuleBasedCollator not yet supported.");
        }
    } else if (comparatorClass != null) {
        return (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    }
    return defaultComparator;
}

private void processSpecialParameters() {
    for (Iterator itSpecial = specialParameter.iterator(); itSpecial.hasNext();) {
        Parameter par = (Parameter) itSpecial.next();
        useParameter(par);
    }
}