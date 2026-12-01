public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateInsertionIndex(index);

  if (isDuplicateAt(index, item)) {
    return;
  }

  DragDropItem<T> dragDropItem = new DragDropItem<>(item);
  insertItem(index, dragDropItem);
  updateDraggable();
  registerDropListeners(dragDropItem);
  registerDragListeners(dragDropItem);
}

private void validateInsertionIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isDuplicateAt(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insertItem(int index, DragDropItem<T> item) {
  if (index == 0) {
    items.addFirst(item);
    getContent().addComponentAsFirst(item);
    return;
  }

  if (index == items.size()) {
    items.add(item);
    getContent().add(item);
    item.setDropAfterEnabled(true);
    return;
  }

  DragDropItem<T> currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);
  items.add(index, item);
  getContent().addComponentAtIndex(componentIndex, item);
}

private void registerDropListeners(DragDropItem<T> item) {
  item.addDropBeforeListener(event ->
      event.getDragSourceComponent().ifPresent(source ->
          moveIfCompatible(source, event.getComponent(), 0)));

  item.addDropAfterListener(event ->
      event.getDragSourceComponent().ifPresent(source ->
          moveIfCompatible(source, event.getComponent(), 1)));
}

private void moveIfCompatible(Object source, Object target, int positionOffset) {
  DragDropItem<T> sourceItem = asCompatibleItem(source);
  DragDropItem<T> targetItem = asCompatibleItem(target);

  if (sourceItem == null || targetItem == null) {
    return;
  }

  move(items.indexOf(targetItem) + positionOffset, sourceItem);
}

@SuppressWarnings("unchecked")
private DragDropItem<T> asCompatibleItem(Object candidate) {
  if (!(candidate instanceof DragDropItem<?>)) {
    return null;
  }

  DragDropItem<?> candidateItem = (DragDropItem<?>) candidate;
  if (!itemClazz.equals(candidateItem.getItem().getClass())) {
    return null;
  }

  return (DragDropItem<T>) candidateItem;
}

private void registerDragListeners(DragDropItem<T> item) {
  item.addDragStartListener(event -> handleDragStart(event.getComponent()));
  item.addDragEndListener(event -> handleDragEnd(event.getComponent()));
}

private void handleDragStart(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(true));

  int draggedIndex = items.indexOf(draggedItem);
  disableAdjacentDropTargets(draggedIndex);

  draggedItem.setDropActive(false);
  draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void disableAdjacentDropTargets(int draggedIndex) {
  if (draggedIndex > 0) {
    items.get(draggedIndex - 1).setDropAfterEnabled(false);
  }

  if (draggedIndex < items.size() - 1) {
    items.get(draggedIndex + 1).setDropBeforeEnabled(false);
  }
}

private void handleDragEnd(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(false));
  draggedItem.setClassName(INVISIBLE_CSS, false);
  updateDropTargets();
}