private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    
    boolean cacheDirty = false;
    Hashtable dependencyMap = new Hashtable();
    CacheFileInfo cacheInfo = getCacheFileInfo();
    
    if (cacheInfo.cacheFileExists) {
        dependencyMap = readCachedDependencies(cacheInfo.cacheFile);
    }
    
    cacheDirty = processClassFiles(dependencyMap, cacheInfo);
    
    processClasspathDependencies(dependencyMap);
    
    writeCacheIfDirty(dependencyMap, cacheDirty);
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private CacheFileInfo getCacheFileInfo() {
    CacheFileInfo cacheInfo = new CacheFileInfo();
    
    if (cache != null) {
        cacheInfo.cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheInfo.cacheFileExists = cacheInfo.cacheFile.exists();
        cacheInfo.cacheLastModified = cacheInfo.cacheFile.lastModified();
    }
    
    return cacheInfo;
}

private boolean processClassFiles(Hashtable dependencyMap, CacheFileInfo cacheInfo) throws IOException {
    boolean cacheDirty = false;
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);
        
        Vector dependencyList = getDependencyList(info, dependencyMap, cacheInfo);
        if (dependencyList == null) {
            dependencyList = analyzeClassDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }
        
        updateAffectedClasses(info, dependencyList);
    }
    
    return cacheDirty;
}

private Vector getDependencyList(ClassFileInfo info, Hashtable dependencyMap, CacheFileInfo cacheInfo) {
    if (cacheInfo.cacheFileExists && 
        cacheInfo.cacheLastModified > info.absoluteFile.lastModified()) {
        return (Vector) dependencyMap.get(info.className);
    }
    return null;
}

private Vector analyzeClassDependencies(ClassFileInfo info) throws IOException {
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

private void processClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        AntClassLoader loader = null;
        
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable classpathFileCache = new Hashtable();
            Object nullFileMarker = new Object();
            
            processDependenciesForAllClasses(dependencyMap, loader, classpathFileCache, nullFileMarker);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processDependenciesForAllClasses(Hashtable dependencyMap, 
                                             AntClassLoader loader,
                                             Hashtable classpathFileCache, 
                                             Object nullFileMarker) throws IOException {
    for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = (String) e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        
        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);
        
        processEachDependency(className, dependencyList, loader, 
                             classpathFileCache, nullFileMarker, dependencies);
    }
}

private void processEachDependency(String className, 
                                  Vector dependencyList,
                                  AntClassLoader loader,
                                  Hashtable classpathFileCache, 
                                  Object nullFileMarker,
                                  Hashtable dependencies) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        
        Object classpathFileObject = getClasspathFileObject(dependency, loader, classpathFileCache, nullFileMarker);
        
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(String dependency, 
                                     AntClassLoader loader,
                                     Hashtable classpathFileCache, 
                                     Object nullFileMarker) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    
    if (classpathFileObject == null) {
        classpathFileObject = resolveClasspathFileObject(dependency, loader, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    
    return classpathFileObject;
}

private Object resolveClasspathFileObject(String dependency, 
                                         AntClassLoader loader, 
                                         Object nullFileMarker) throws IOException {
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return nullFileMarker;
    }
    
    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);
    
    if (classURL != null) {
        return createFileFromURL(classURL);
    }
    
    return nullFileMarker;
}

private Object createFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        return createFileFromJarURL(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}

private File createFileFromJarURL(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private void writeCacheIfDirty(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private static class CacheFileInfo {
    File cacheFile;
    boolean cacheFileExists = false;
    long cacheLastModified = Long.MAX_VALUE;
}