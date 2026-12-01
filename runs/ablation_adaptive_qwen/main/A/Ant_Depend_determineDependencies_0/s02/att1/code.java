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
        
        Vector dependencyList = getCachedOrFreshDependencies(
            info, dependencyMap, cacheFileExists, cacheLastModified);
        
        if (dependencyList == null) {
            dependencyList = analyzeClassDependencies(info);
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

private Vector getCachedOrFreshDependencies(ClassFileInfo info, 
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

private Vector analyzeClassDependencies(ClassFileInfo info) {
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
        AntClassLoader loader = null;
        
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable classpathFileCache = new Hashtable();
            Object nullFileMarker = new Object();
            
            processEachClassForClasspath(dependencyMap, loader, 
                                        classpathFileCache, nullFileMarker);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processEachClassForClasspath(Hashtable dependencyMap, 
                                        AntClassLoader loader,
                                        Hashtable classpathFileCache, 
                                        Object nullFileMarker) throws IOException {
    for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = (String) e.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);
            
        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);
        
        processEachDependency(className, dependencyList, loader, 
                             classpathFileCache, nullFileMarker, dependencies);
    }
}

private void processEachDependency(String className, Vector dependencyList,
                                 AntClassLoader loader, Hashtable classpathFileCache,
                                 Object nullFileMarker, Hashtable dependencies) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        Object classpathFileObject = getClasspathFileObject(
            dependency, loader, classpathFileCache, nullFileMarker);
            
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile,
                Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(String dependency, AntClassLoader loader,
                                     Hashtable classpathFileCache, Object nullFileMarker) 
                                     throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    
    if (classpathFileObject == null) {
        classpathFileObject = resolveClasspathFileObject(dependency, loader, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    
    return classpathFileObject;
}

private Object resolveClasspathFileObject(String dependency, AntClassLoader loader, 
                                        Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        
        if (classURL != null) {
            classpathFileObject = createFileFromURL(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    logDependencyInfo(dependency, classpathFileObject);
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
    
    return null;
}

private void logDependencyInfo(String dependency, Object classpathFileObject) {
    if (classpathFileObject instanceof File) {
        log("Class depends on " + classpathFileObject + " due to " + dependency, 
            Project.MSG_DEBUG);
    }
}

private void saveDependencyCache(Hashtable dependencyMap, boolean cacheDirty) 
                               throws IOException {
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}