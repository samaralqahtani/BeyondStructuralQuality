public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateInsertionIndex(index);

  if (isItemAlreadyAt(index, item)) {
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

private boolean isItemAlreadyAt(int index, T item) {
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
      event.getDragSourceComponent().ifPresent(
          source -> handleDrop(source, event.getComponent(), 0)));

  item.addDropAfterListener(event ->
      event.getDragSourceComponent().ifPresent(
          source -> handleDrop(source, event.getComponent(), 1)));
}

private void handleDrop(Object source, Object target, int positionOffset) {
  if (!isCompatibleDragDropItem(source) || !isCompatibleDragDropItem(target)) {
    return;
  }

  DragDropItem<?> sourceItem = (DragDropItem<?>) source;
  DragDropItem<?> targetItem = (DragDropItem<?>) target;
  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, castDragDropItem(sourceItem));
}

private boolean isCompatibleDragDropItem(Object candidate) {
  if (!(candidate instanceof DragDropItem<?>)) {
    return false;
  }

  DragDropItem<?> dragDropItem = (DragDropItem<?>) candidate;
  return itemClazz.equals(dragDropItem.getItem().getClass());
}

@SuppressWarnings("unchecked")
private DragDropItem<T> castDragDropItem(DragDropItem<?> item) {
  return (DragDropItem<T>) item;
}

private void registerDragListeners(DragDropItem<T> item) {
  item.addDragStartListener(event -> handleDragStart(item));
  item.addDragEndListener(event -> handleDragEnd(item));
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