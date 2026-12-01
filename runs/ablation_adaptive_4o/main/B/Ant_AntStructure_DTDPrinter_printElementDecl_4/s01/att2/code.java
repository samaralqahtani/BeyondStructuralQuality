public void printElementDecl(PrintWriter out, Project p, String name, Class element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    printElementDefinition(out, name, element, ih);
    printAttributeList(out, name, ih);

    Vector nestedElements = getNestedElements(ih, element);
    printNestedElements(out, p, nestedElements, ih);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private void printElementDefinition(PrintWriter out, String name, Class element, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ").append(name).append(" ");

    if (Reference.class.equals(element)) {
        sb.append("EMPTY>").append(LINE_SEP)
          .append("<!ATTLIST ").append(name).append(LINE_SEP)
          .append("          id ID #IMPLIED").append(LINE_SEP)
          .append("          refid IDREF #IMPLIED").append(">").append(LINE_SEP);
        out.println(sb);
        return;
    }

    Vector nestedElements = getNestedElements(ih, element);
    if (nestedElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(").append(String.join(" | ", nestedElements)).append(")");
        if (nestedElements.size() > 1 || !nestedElements.firstElement().equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
    out.println(sb);
}

private Vector getNestedElements(IntrospectionHelper ih, Class element) {
    Vector nestedElements = new Vector();
    if (ih.supportsCharacters()) {
        nestedElements.addElement("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        nestedElements.addElement(TASKS);
    }
    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        nestedElements.addElement(e.nextElement());
    }
    return nestedElements;
}

private void printAttributeList(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ATTLIST ").append(name).append(LINE_SEP)
        .append("          id ID #IMPLIED");

    Enumeration attributes = ih.getAttributes();
    while (attributes.hasMoreElements()) {
        String attrName = (String) attributes.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }
        sb.append(LINE_SEP).append("          ").append(attrName).append(" ");
        sb.append(getAttributeType(ih, attrName)).append("#IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private String getAttributeType(IntrospectionHelper ih, String attrName) {
    Class type = ih.getAttributeType(attrName);
    if (type.equals(Boolean.class) || type.equals(Boolean.TYPE)) {
        return BOOLEAN + " ";
    } else if (Reference.class.isAssignableFrom(type)) {
        return "IDREF ";
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        return getEnumeratedAttributeType(type);
    } else if (isEnumType(type)) {
        return getEnumType(type);
    } else {
        return "CDATA ";
    }
}

private String getEnumeratedAttributeType(Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            return "CDATA ";
        }
        return "(" + String.join(" | ", values) + ") ";
    } catch (InstantiationException | IllegalAccessException e) {
        return "CDATA ";
    }
}

private boolean isEnumType(Class type) {
    return type.getSuperclass() != null && type.getSuperclass().getName().equals("java.lang.Enum");
}

private String getEnumType(Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values").invoke(null);
        if (values.length == 0) {
            return "CDATA ";
        }
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append(type.getMethod("name").invoke(values[i]));
        }
        sb.append(") ");
        return sb.toString();
    } catch (Exception e) {
        return "CDATA ";
    }
}

private void printNestedElements(PrintWriter out, Project p, Vector nestedElements, IntrospectionHelper ih) {
    for (Object nestedElement : nestedElements) {
        String nestedName = (String) nestedElement;
        if (!"#PCDATA".equals(nestedName) && !TASKS.equals(nestedName) && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}