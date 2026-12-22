(function () {
  "use strict";

  // Static markup is admitted before it reaches the client. This first script
  // removes direct outbound channels, every new browsing-context entry, and
  // every string-to-HTML API. Native still owns HTTP(S), local resources,
  // navigation, response headers, downloads, and external schemes.
  var defineProperty = Object.defineProperty;
  var getOwnPropertyDescriptor = Object.getOwnPropertyDescriptor;
  var getPrototypeOf = Object.getPrototypeOf;
  var apply = Reflect.apply;
  var stringValue = String;
  var lower = String.prototype.toLowerCase;
  var lastIndexOf = String.prototype.lastIndexOf;
  var slice = String.prototype.slice;
  var SafeDOMException = window.DOMException;
  var SafeError = window.Error;
  var XHTML_NAMESPACE = "http://www.w3.org/1999/xhtml";
  var blockedElements = {
    iframe: true,
    frame: true,
    frameset: true,
    object: true,
    embed: true,
    applet: true,
    portal: true,
    fencedframe: true,
    webview: true
  };

  function call(fn, receiver, args) {
    return apply(fn, receiver, args);
  }

  function descriptor(target, name) {
    for (var value = target; value; value = getPrototypeOf(value)) {
      var result = getOwnPropertyDescriptor(value, name);
      if (result) return result;
    }
    return null;
  }

  function deny(name) {
    var message = "Disabled by Playable sandbox: " + name;
    try {
      throw new SafeDOMException(message, "SecurityError");
    } catch (error) {
      if (error && error.name === "SecurityError") throw error;
      var fallback = new SafeError(message);
      fallback.name = "SecurityError";
      throw fallback;
    }
  }

  function lockUndefined(target, name) {
    if (!target) return;
    try {
      defineProperty(target, name, {
        configurable: false,
        enumerable: false,
        writable: false,
        value: undefined
      });
    } catch (_) {}
  }

  function lockBlockedConstructor(target, name) {
    if (!target || !descriptor(target, name)) return;
    var blocked = function () { deny(name); };
    try {
      defineProperty(target, name, {
        configurable: false,
        enumerable: false,
        writable: false,
        value: blocked
      });
    } catch (_) {}
  }

  function hideOnPrototypeChain(target, name) {
    for (var value = target; value; value = getPrototypeOf(value)) {
      if (getOwnPropertyDescriptor(value, name)) lockUndefined(value, name);
    }
    lockUndefined(target, name);
  }

  function blockMethod(target, name) {
    if (!target || !descriptor(target, name)) return;
    try {
      defineProperty(target, name, {
        configurable: false,
        enumerable: false,
        writable: false,
        value: undefined
      });
    } catch (_) {}
  }

  function wrapMethod(target, name, wrapper) {
    if (!target) return;
    var methodDescriptor = descriptor(target, name);
    var original = methodDescriptor && methodDescriptor.value;
    if (typeof original !== "function") return;
    try {
      defineProperty(target, name, {
        configurable: false,
        enumerable: methodDescriptor.enumerable,
        writable: false,
        value: wrapper(original)
      });
    } catch (_) {}
  }

  function disableSetter(target, name) {
    if (!target) return;
    var propertyDescriptor = descriptor(target, name);
    if (!propertyDescriptor || !propertyDescriptor.set) return;
    try {
      defineProperty(target, name, {
        configurable: false,
        enumerable: propertyDescriptor.enumerable,
        get: propertyDescriptor.get,
        set: function () { deny(name); }
      });
    } catch (_) {}
  }

  function normalizedElementName(value) {
    var name = stringValue(value);
    var separator = call(lastIndexOf, name, [":"]);
    var localName = separator < 0 ? name : call(slice, name, [separator + 1]);
    return {
      original: name,
      localName: call(lower, localName, [])
    };
  }

  function installDOMSandbox(targetWindow) {
    var documentProto = targetWindow.Document && targetWindow.Document.prototype;
    var elementProto = targetWindow.Element && targetWindow.Element.prototype;
    var shadowRootProto = targetWindow.ShadowRoot && targetWindow.ShadowRoot.prototype;
    var rangeProto = targetWindow.Range && targetWindow.Range.prototype;
    var parserProto = targetWindow.DOMParser && targetWindow.DOMParser.prototype;
    var iframeProto = targetWindow.HTMLIFrameElement && targetWindow.HTMLIFrameElement.prototype;

    wrapMethod(documentProto, "createElement", function (original) {
      return function (name, options) {
        var normalized = normalizedElementName(name);
        if (blockedElements[normalized.localName] === true) deny(normalized.localName);
        return options === undefined
          ? call(original, this, [normalized.original])
          : call(original, this, [normalized.original, options]);
      };
    });
    wrapMethod(documentProto, "createElementNS", function (original) {
      return function (namespace, qualifiedName, options) {
        var normalizedNamespace = namespace == null ? null : stringValue(namespace);
        var normalized = normalizedElementName(qualifiedName);
        if (normalizedNamespace === XHTML_NAMESPACE &&
            blockedElements[normalized.localName] === true) {
          deny(normalized.localName);
        }
        return options === undefined
          ? call(original, this, [normalizedNamespace, normalized.original])
          : call(original, this, [normalizedNamespace, normalized.original, options]);
      };
    });

    ["write", "writeln", "open", "execCommand"].forEach(function (name) {
      blockMethod(documentProto, name);
    });
    ["insertAdjacentHTML", "setHTML", "setHTMLUnsafe"].forEach(function (name) {
      blockMethod(elementProto, name);
      blockMethod(shadowRootProto, name);
    });
    blockMethod(rangeProto, "createContextualFragment");
    blockMethod(parserProto, "parseFromString");
    blockMethod(targetWindow.Document, "parseHTML");
    blockMethod(targetWindow.Document, "parseHTMLUnsafe");
    disableSetter(elementProto, "innerHTML");
    disableSetter(elementProto, "outerHTML");
    disableSetter(shadowRootProto, "innerHTML");
    disableSetter(iframeProto, "srcdoc");
    lockBlockedConstructor(targetWindow, "DOMParser");
  }

  function install(targetWindow) {
    if (!targetWindow || targetWindow.__playableRtcNetworkGuard === true) return;

    installDOMSandbox(targetWindow);

    var blockedConstructors = [
      "RTCPeerConnection", "webkitRTCPeerConnection", "mozRTCPeerConnection",
      "RTCDataChannel", "WebSocket", "WebSocketStream", "WebTransport",
      "EventSource", "Worker", "SharedWorker", "ServiceWorkerContainer",
      "PresentationRequest", "HTMLIFrameElement", "HTMLFrameElement"
    ];
    for (var index = 0; index < blockedConstructors.length; index++) {
      lockBlockedConstructor(targetWindow, blockedConstructors[index]);
    }
    lockUndefined(targetWindow, "open");
    lockUndefined(targetWindow, "showModalDialog");

    // fetch/XMLHttpRequest deliberately remain available. Native serves
    // same-origin package files and fail-closes every miss or foreign origin.
    var navigator = targetWindow.navigator;
    var serviceWorker = navigator && navigator.serviceWorker;
    if (navigator) {
      hideOnPrototypeChain(navigator, "sendBeacon");
      hideOnPrototypeChain(navigator, "serviceWorker");
    }
    hideOnPrototypeChain(serviceWorker, "register");
    lockUndefined(targetWindow.Navigator && targetWindow.Navigator.prototype, "sendBeacon");
    lockUndefined(targetWindow.Navigator && targetWindow.Navigator.prototype, "serviceWorker");

    if (targetWindow.documentPictureInPicture) {
      hideOnPrototypeChain(targetWindow.documentPictureInPicture, "requestWindow");
    }

    defineProperty(targetWindow, "__playableRtcNetworkGuard", {
      configurable: false,
      enumerable: false,
      writable: false,
      value: true
    });
    defineProperty(targetWindow, "__playableOfflineProfileInstalled", {
      configurable: false,
      enumerable: false,
      writable: false,
      value: true
    });
  }

  install(window);
})();
