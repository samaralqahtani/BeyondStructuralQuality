public void configure() {
    if (isConfigured) {
        return;
    }
    isConfigured = true;

    initializeDefaults();
    processConfigParameters();
    configureAlgorithm();
    configureCache();
    configureComparator();
    processSpecialParameters();
}

private void initializeDefaults() {
    Project p = getProject();
    String filename = "cache.properties";
    File cachefile;

    if (p != null) {
        cachefile = new File(p.getBaseDir(), filename);
        p.addBuildListener(this);
    } else {
        cachefile = new File(filename);
        setDelayUpdate(false);
    }

    defaultCache = new PropertiesfileCache(cachefile);
    defaultAlgorithm = new DigestAlgorithm();
    defaultComparator = new EqualComparator();
}

private void processConfigParameters() {
    for (Iterator itConfig = configParameter.iterator(); itConfig.hasNext();) {
        Parameter par = (Parameter) itConfig.next();
        if (par.getName().contains(".")) {
            specialParameter.add(par);
        } else {
            useParameter(par);
        }
    }
    configParameter = new Vector();
}

private void configureAlgorithm() {
    if (algoName != null) {
        switch (algoName.getValue()) {
            case "hashvalue":
                algorithm = new HashvalueAlgorithm();
                break;
            case "digest":
                algorithm = new DigestAlgorithm();
                break;
            case "checksum":
                algorithm = new ChecksumAlgorithm();
                break;
            default:
                throw new BuildException("Unknown algorithm name: " + algoName.getValue());
        }
    } else if (algorithmClass != null) {
        algorithm = (Algorithm) loadClass(algorithmClass, "is not an Algorithm.", Algorithm.class);
    } else {
        algorithm = defaultAlgorithm;
    }
}

private void configureCache() {
    if (cacheName != null) {
        if ("propertyfile".equals(cacheName.getValue())) {
            cache = new PropertiesfileCache();
        } else {
            throw new BuildException("Unknown cache name: " + cacheName.getValue());
        }
    } else if (cacheClass != null) {
        cache = (Cache) loadClass(cacheClass, "is not a Cache.", Cache.class);
    } else {
        cache = defaultCache;
    }
}

private void configureComparator() {
    if (compName != null) {
        switch (compName.getValue()) {
            case "equal":
                comparator = new EqualComparator();
                break;
            case "rule":
                throw new BuildException("RuleBasedCollator not yet supported.");
            default:
                throw new BuildException("Unknown comparator name: " + compName.getValue());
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