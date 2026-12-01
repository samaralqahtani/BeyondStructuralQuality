private void determineDependencies() throws IOException {
    initializeDataStructures();
    
    CacheInfo cacheInfo = processCache();
    boolean cacheDirty = false;
    
    cacheDirty = analyzeClassDependencies(cacheInfo.dependencyMap, cacheDirty);
    determineClasspathDependencies(cacheInfo.dependencyMap);
    
    writeCacheIfDirty(cacheInfo.cacheFile, cacheInfo.cacheDirty, cacheDirty);
}

private void initializeDataStructures() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private CacheInfo processCache() throws IOException {
    CacheInfo cacheInfo = new CacheInfo();
    
    if (cache != null) {
        cacheInfo.cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheInfo.cacheFileExists = cacheInfo.cacheFile.exists();
        cacheInfo.cacheLastModified = cacheInfo.cacheFile.lastModified();
        cacheInfo.cacheDirty = false;
        
        if (cacheInfo.cacheFileExists) {
            cacheInfo.dependencyMap = readCachedDependencies(cacheInfo.cacheFile);
        } else {
            cacheInfo.dependencyMap = new Hashtable();
        }
    } else {
        cacheInfo.dependencyMap = new Hashtable();
    }
    
    return cacheInfo;
}

private boolean analyzeClassDependencies(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    Vector classFiles = getClassFiles(destPath);
    Enumeration classfileEnum = classFiles.elements();
    
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        cacheDirty = processSingleClassDependency(info, dependencyMap, cacheDirty);
    }
    
    return cacheDirty;
}

private boolean processSingleClassDependency(ClassFileInfo info, Hashtable dependencyMap, boolean cacheDirty) 
        throws IOException {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);

    Vector dependencyList = getCachedOrAnalyzeDependencies(info, dependencyMap, cacheDirty);
    
    if (dependencyList == null) {
        dependencyList = analyzeDependenciesFromScratch(info);
        dependencyMap.put(info.className, dependencyList);
        cacheDirty = true;
    }

    updateAffectedClasses(info, dependencyList);
    return cacheDirty;
}

private Vector getCachedOrAnalyzeDependencies(ClassFileInfo info, Hashtable dependencyMap, boolean cacheDirty) {
    Vector dependencyList = null;
    
    if (cache != null) {
        dependencyList = getCachedDependencies(info, dependencyMap);
    }
    
    return dependencyList;
}

private Vector getCachedDependencies(ClassFileInfo info, Hashtable dependencyMap) {
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    long cacheLastModified = cacheFile.lastModified();
    
    if (cacheFile.exists() && cacheLastModified > info.absoluteFile.lastModified()) {
        return (Vector) dependencyMap.get(info.className);
    }
    
    return null;
}

private Vector analyzeDependenciesFromScratch(ClassFileInfo info) throws IOException {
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
        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
        
        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        processClasspathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processClasspathDependencies(Hashtable dependencyMap, Path checkPath) throws IOException {
    classpathDependencies = new Hashtable();
    AntClassLoader loader = null;
    
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        
        for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = (String) e.nextElement();
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            
            Vector dependencyList = (Vector) dependencyMap.get(className);
            Hashtable dependencies = new Hashtable();
            classpathDependencies.put(className, dependencies);
            
            processDependenciesForClass(className, dependencyList, dependencies, 
                                      classpathFileCache, nullFileMarker, loader);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processDependenciesForClass(String className, Vector dependencyList, 
                                       Hashtable dependencies, Hashtable classpathFileCache, 
                                       Object nullFileMarker, AntClassLoader loader) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        Object classpathFileObject = classpathFileCache.get(dependency);
        
        if (classpathFileObject == null) {
            classpathFileObject = processDependency(dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object processDependency(String dependency, AntClassLoader loader, Object nullFileMarker) 
        throws IOException {
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        
        if (classURL != null) {
            classpathFileObject = extractFileFromURL(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    return classpathFileObject;
}

private Object extractFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        return extractJarFile(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    
    return null;
}

private File extractJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private void writeCacheIfDirty(File cacheFile, boolean cacheExists, boolean cacheDirty) throws IOException {
    if (cache != null && (cacheDirty || !cacheExists)) {
        writeCachedDependencies(new Hashtable());
    }
}

private static class CacheInfo {
    File cacheFile;
    boolean cacheFileExists;
    long cacheLastModified;
    boolean cacheDirty;
    Hashtable dependencyMap;
}