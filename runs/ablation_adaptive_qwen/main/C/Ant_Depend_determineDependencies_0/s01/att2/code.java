private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    
    Hashtable dependencyMap = loadDependencyCache();
    
    processClassFiles(dependencyMap);
    
    determineClasspathDependencies(dependencyMap);
    
    saveDependencyCacheIfNeeded(dependencyMap);
}

private void initializeDependencyMaps() {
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

private void processClassFiles(Hashtable dependencyMap) throws IOException {
    boolean cacheDirty = false;
    long cacheLastModified = getCacheLastModified();
    
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        processClassFile(info, dependencyMap, cacheLastModified);
        cacheDirty |= updateDependenciesForClass(info, dependencyMap);
    }
}

private long getCacheLastModified() {
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            return cacheFile.lastModified();
        }
    }
    return Long.MAX_VALUE;
}

private void processClassFile(ClassFileInfo info, Hashtable dependencyMap, long cacheLastModified) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private boolean updateDependenciesForClass(ClassFileInfo info, Hashtable dependencyMap) 
        throws IOException {
    Vector dependencyList = getCachedOrAnalyzedDependencies(info, dependencyMap, cacheLastModified);
    updateAffectedClasses(info, dependencyList);
    return dependencyList == null; // Indicates cache was dirty
}

private Vector getCachedOrAnalyzedDependencies(ClassFileInfo info, Hashtable dependencyMap, 
        long cacheLastModified) throws IOException {
    Vector dependencyList = null;
    
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists() && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = (Vector) dependencyMap.get(info.className);
        }
    }
    
    if (dependencyList == null) {
        dependencyList = analyzeClassDependencies(info);
        dependencyMap.put(info.className, dependencyList);
    }
    
    return dependencyList;
}

private Vector analyzeClassDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    Enumeration depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        Object o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    Enumeration depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = (String) depEnum.nextElement();
        Hashtable affectedClasses = getOrCreateAffectedClasses(dependentClass);
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private Hashtable getOrCreateAffectedClasses(String dependentClass) {
    Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
    if (affectedClasses == null) {
        affectedClasses = new Hashtable();
        affectedClassMap.put(dependentClass, affectedClasses);
    }
    return affectedClasses;
}

private void determineClasspathDependencies(Hashtable dependencyMap) {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        classpathDependencies = buildClasspathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private Hashtable buildClasspathDependencies(Hashtable dependencyMap, Path checkPath) {
    Hashtable classpathDeps = new Hashtable();
    AntClassLoader loader = null;
    
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        
        for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = (String) e.nextElement();
            processClasspathDependenciesForClass(className, dependencyMap, 
                    classpathDeps, loader, classpathFileCache, nullFileMarker);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
    
    return classpathDeps;
}

private void processClasspathDependenciesForClass(String className, Hashtable dependencyMap,
        Hashtable classpathDeps, AntClassLoader loader, Hashtable classpathFileCache, 
        Object nullFileMarker) {
    log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
    
    Vector dependencyList = (Vector) dependencyMap.get(className);
    Hashtable dependencies = new Hashtable();
    classpathDeps.put(className, dependencies);
    
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        processSingleClasspathDependency(dependency, className, loader, 
                classpathFileCache, nullFileMarker, dependencies);
    }
}

private void processSingleClasspathDependency(String dependency, String className,
        AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker,
        Hashtable dependencies) {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.get(dependency);
    
    if (classpathFileObject == null) {
        classpathFileObject = resolveClasspathFileObject(dependency, loader);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    
    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object resolveClasspathFileObject(String dependency, AntClassLoader loader) {
    Object nullFileMarker = new Object();
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        try {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);
            
            if (classURL != null) {
                classpathFileObject = createFileFromURL(classURL);
            }
        } catch (IOException e) {
            log("Error resolving classpath dependency: " + e.getMessage(), Project.MSG_WARN);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    return classpathFileObject;
}

private Object createFileFromURL(URL classURL) throws IOException {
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
    
    return new Object(); // Fallback
}

private void saveDependencyCacheIfNeeded(Hashtable dependencyMap) throws IOException {
    if (cache != null) {
        writeCachedDependencies(dependencyMap);
    }
}