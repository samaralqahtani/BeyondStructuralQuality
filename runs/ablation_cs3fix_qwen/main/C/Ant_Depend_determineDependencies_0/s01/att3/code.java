private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;
    Hashtable dependencyMap = loadDependencyCache();
    
    cacheDirty = analyzeClassDependencies(dependencyMap);
    
    determineClasspathDependencies(dependencyMap);
    
    saveDependencyCache(dependencyMap, cacheDirty);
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

private boolean analyzeClassDependencies(Hashtable dependencyMap) throws IOException {
    boolean cacheDirty = false;
    File cacheFile = getCacheFile();
    long cacheLastModified = getCacheLastModified(cacheFile);
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    
    Vector classFiles = getClassFiles(destPath);
    for (Enumeration classfileEnum = classFiles.elements(); classfileEnum.hasMoreElements();) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        classFileInfoMap.put(info.className, info);
        
        Vector dependencyList = getCachedOrAnalyzeDependency(
            dependencyMap, info, cacheFileExists, cacheLastModified);
            
        if (dependencyList == null) {
            dependencyList = analyzeClassFileDependencies(info);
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

private Vector getCachedOrAnalyzeDependency(Hashtable dependencyMap, 
                                           ClassFileInfo info, 
                                           boolean cacheFileExists, 
                                           long cacheLastModified) {
    Vector dependencyList = null;
    
    if (cache != null && cacheFileExists 
        && cacheLastModified > info.absoluteFile.lastModified()) {
        dependencyList = (Vector) dependencyMap.get(info.className);
    }
    
    return dependencyList;
}

private Vector analyzeClassFileDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    for (Enumeration depEnum = analyzer.getClassDependencies(); depEnum.hasMoreElements();) {
        Object dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    for (Enumeration depEnum = dependencyList.elements(); depEnum.hasMoreElements();) {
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

private void processClasspathDependencies(Hashtable dependencyMap, Path checkPath) 
        throws IOException {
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
            
            processDependencyList(className, dependencyList, classpathFileCache, 
                                nullFileMarker, dependencies, loader);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processDependencyList(String className, Vector dependencyList,
                                 Hashtable classpathFileCache, Object nullFileMarker,
                                 Hashtable dependencies, AntClassLoader loader) 
        throws IOException {
    for (Enumeration e2 = dependencyList.elements(); e2.hasMoreElements();) {
        String dependency = (String) e2.nextElement();
        Object classpathFileObject = classpathFileCache.get(dependency);
        
        if (classpathFileObject == null) {
            classpathFileObject = resolveClasspathFileObject(dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object resolveClasspathFileObject(String dependency, AntClassLoader loader, 
                                        Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        
        if (classURL != null) {
            classpathFileObject = createClasspathFileObject(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    return classpathFileObject;
}

private Object createClasspathFileObject(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        return createJarFileObject(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return new Object(); // fallback
}

private File createJarFileObject(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private void saveDependencyCache(Hashtable dependencyMap, boolean cacheDirty) 
        throws IOException {
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}