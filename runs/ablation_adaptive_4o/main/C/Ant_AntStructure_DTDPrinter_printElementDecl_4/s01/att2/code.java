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
    printAttributesDefinition(out, name, ih);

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
    appendElementContent(sb, nestedElements);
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

private void appendElementContent(StringBuffer sb, Vector nestedElements) {
    if (nestedElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(");
        for (int i = 0; i < nestedElements.size(); i++) {
            if (i != 0) {
                sb.append(" | ");
            }
            sb.append(nestedElements.elementAt(i));
        }
        sb.append(")");
        if (nestedElements.size() > 1 || !nestedElements.elementAt(0).equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
}

private void printAttributesDefinition(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ATTLIST ").append(name)
        .append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration attributes = ih.getAttributes();
    while (attributes.hasMoreElements()) {
        String attrName = (String) attributes.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }
        appendAttributeDefinition(sb, attrName, ih.getAttributeType(attrName));
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private void appendAttributeDefinition(StringBuffer sb, String attrName, Class type) {
    sb.append(LINE_SEP).append("          ").append(attrName).append(" ");
    if (type.equals(Boolean.class) || type.equals(Boolean.TYPE)) {
        sb.append(BOOLEAN).append(" ");
    } else if (Reference.class.isAssignableFrom(type)) {
        sb.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttribute(sb, type);
    } else if (isEnumType(type)) {
        appendEnumAttribute(sb, type);
    } else {
        sb.append("CDATA ");
    }
    sb.append("#IMPLIED");
}

private void appendEnumeratedAttribute(StringBuffer sb, Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            sb.append("CDATA ");
        } else {
            sb.append("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(values[i]);
            }
            sb.append(") ");
        }
    } catch (InstantiationException e) {
        sb.append("CDATA ");
    } catch (IllegalAccessException e) {
        sb.append("CDATA ");
    }
}

private void appendEnumAttribute(StringBuffer sb, Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null).invoke(null, (Object[]) null);
        if (values.length == 0) {
            sb.append("CDATA ");
        } else {
            sb.append("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(type.getMethod("name", (Class[]) null).invoke(values[i], (Object[]) null));
            }
            sb.append(") ");
        }
    } catch (Exception e) {
        sb.append("CDATA ");
    }
}

private boolean isEnumType(Class type) {
    return type.getSuperclass() != null && "java.lang.Enum".equals(type.getSuperclass().getName());
}

private void printNestedElements(PrintWriter out, Project p, Vector nestedElements, IntrospectionHelper ih) {
    for (int i = 0; i < nestedElements.size(); i++) {
        String nestedName = (String) nestedElements.elementAt(i);
        if (!"#PCDATA".equals(nestedName) && !TASKS.equals(nestedName) && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}