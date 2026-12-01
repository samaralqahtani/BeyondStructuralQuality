private void determineDependencies() throws IOException {
    initializeDataStructures();
    
    Hashtable dependencyMap = loadDependencyCache();
    boolean cacheDirty = processClassFiles(dependencyMap);
    
    processClasspathDependencies(dependencyMap);
    
    saveDependencyCache(dependencyMap, cacheDirty);
}

private void initializeDataStructures() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable loadDependencyCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
    
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    
    return dependencyMap;
}

private boolean processClassFiles(Hashtable dependencyMap) throws IOException {
    boolean cacheDirty = false;
    File cacheFile = getCacheFile();
    long cacheLastModified = getCacheLastModified(cacheFile);
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        classFileInfoMap.put(info.className, info);
        
        Vector dependencyList = getCachedOrCalculatedDependencies(
            info, dependencyMap, cacheFileExists, cacheLastModified);
            
        if (dependencyList == null) {
            dependencyList = calculateDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }
        
        updateAffectedClasses(info, dependencyList);
    }
    
    return cacheDirty;
}

private File getCacheFile() {
    return cache != null ? new File(cache, CACHE_FILE_NAME) : null;
}

private long getCacheLastModified(File cacheFile) {
    return cacheFile != null && cacheFile.exists() ? cacheFile.lastModified() : Long.MAX_VALUE;
}

private Vector getCachedOrCalculatedDependencies(ClassFileInfo info, 
                                                 Hashtable dependencyMap, 
                                                 boolean cacheFileExists, 
                                                 long cacheLastModified) {
    Vector dependencyList = null;
    
    if (cache != null && cacheFileExists 
        && cacheLastModified > info.absoluteFile.lastModified()) {
        dependencyList = (Vector) dependencyMap.get(info.className);
    }
    
    return dependencyList;
}

private Vector calculateDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    Enumeration depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        Object dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    Enumeration depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = (String) depEnum.nextElement();
        
        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void processClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        processClasspathForDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processClasspathForDependencies(Hashtable dependencyMap, Path checkPath) 
        throws IOException {
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        
        for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = (String) e.nextElement();
            log("Determining classpath dependencies for " + className,
                Project.MSG_DEBUG);
                
            Vector dependencyList = (Vector) dependencyMap.get(className);
            Hashtable dependencies = new Hashtable();
            classpathDependencies.put(className, dependencies);
            
            processDependenciesForClass(dependencyList, dependencies, 
                                      classpathFileCache, nullFileMarker, loader, className);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processDependenciesForClass(Vector dependencyList, 
                                       Hashtable dependencies,
                                       Hashtable classpathFileCache,
                                       Object nullFileMarker,
                                       AntClassLoader loader,
                                       String className) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        Object classpathFileObject = classpathFileCache.get(dependency);
        
        if (classpathFileObject == null) {
            classpathFileObject = resolveClasspathFile(dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object resolveClasspathFile(String dependency, AntClassLoader loader, Object nullFileMarker) 
        throws IOException {
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        
        if (classURL != null) {
            classpathFileObject = getFileFromURL(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    return classpathFileObject;
}

private Object getFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    
    return null;
}

private void saveDependencyCache(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}