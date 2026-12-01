public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    setDefaultValues();
    setMainAttributes();
    specifyAlgorithm();
    specifyCache();
    specifyComparator();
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
    defaultCache = new PropertiesfileCache(cachefile);
    defaultAlgorithm = new DigestAlgorithm();
    defaultComparator = new EqualComparator();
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
    configParameter = new Vector();
}

private void specifyAlgorithm() {
    if (algoName != null) {
        algorithm = getAlgorithmByName(algoName.getValue());
    } else if (algorithmClass != null) {
        algorithm = (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        algorithm = defaultAlgorithm;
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

private void specifyCache() {
    if (cacheName != null && "propertyfile".equals(cacheName.getValue())) {
        cache = new PropertiesfileCache();
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = defaultCache;
    }
}

private void specifyComparator() {
    if (compName != null) {
        comparator = getComparatorByName(compName.getValue());
    } else if (comparatorClass != null) {
        comparator = (Comparator) loadClass(comparatorClass, "is not a Comparator.", Comparator.class);
    } else {
        comparator = defaultComparator;
    }
}

private Comparator getComparatorByName(String name) {
    if ("equal".equals(name)) {
        return new EqualComparator();
    } else if ("rule".equals(name)) {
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
    specialParameter = new Vector();
}