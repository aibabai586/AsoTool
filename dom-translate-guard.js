/*
 * Client-safety guards, loaded as a beforeInteractive script from the root
 * layout so they run before hydration. Kept as an external file (not an inline
 * <script> in the React tree) because React 19 warns "Encountered a script tag
 * while rendering React component" on every CLIENT re-render of an inline script
 * element — e.g. logout's router.refresh(). Next injects a beforeInteractive
 * `src` outside React's reconciliation, so it runs early and never re-renders.
 *
 * 1. DOM/translator guard — in-browser translators (Google Translate on mobile
 *    Chrome, etc.) mutate React's text nodes, so React's later removeChild /
 *    insertBefore can hit a node the translator already moved -> "node to be
 *    removed is not a child" -> the page white-screens. No-op those two ops
 *    safely when the node isn't actually a child; normal React is untouched.
 * 2. Storage guard — cookies-blocked / private-mode / 3rd-party-iframe contexts
 *    make even READING window.localStorage throw (SecurityError). The app
 *    touches storage in ~128 places; swap in an in-memory shim so none throw.
 *    No-op when storage works.
 */
(function () {
  if (typeof Node !== 'function' || !Node.prototype) return;
  var rm = Node.prototype.removeChild;
  Node.prototype.removeChild = function (child) {
    if (child && child.parentNode !== this) return child;
    return rm.apply(this, arguments);
  };
  var ins = Node.prototype.insertBefore;
  Node.prototype.insertBefore = function (newNode, referenceNode) {
    if (referenceNode && referenceNode.parentNode !== this) return newNode;
    return ins.apply(this, arguments);
  };
})();
(function () {
  function shim() {
    var s = {};
    return {
      getItem: function (k) { return Object.prototype.hasOwnProperty.call(s, k) ? s[k] : null; },
      setItem: function (k, v) { s[k] = String(v); },
      removeItem: function (k) { delete s[k]; },
      clear: function () { s = {}; },
      key: function (i) { return Object.keys(s)[i] || null; },
      get length() { return Object.keys(s).length; }
    };
  }
  ['localStorage', 'sessionStorage'].forEach(function (name) {
    try {
      var w = window[name];
      var t = '__storage_probe__';
      w.setItem(t, '1');
      w.removeItem(t);
    } catch (e) {
      try {
        Object.defineProperty(window, name, { configurable: true, value: shim() });
      } catch (e2) { /* non-configurable — best effort */ }
    }
  });
})();
