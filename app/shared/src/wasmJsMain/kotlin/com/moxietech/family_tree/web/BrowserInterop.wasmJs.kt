@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.moxietech.family_tree.web

// Kept identical to BrowserInterop.js.kt: each js() call is the whole body of a
// top-level function (a Kotlin/Wasm requirement), ES5 syntax only. JS exceptions are
// caught here and reported as values.

private fun jsOrigin(): String = js("window.location.origin")

private fun jsHref(): String = js("window.location.href")

private fun jsAssign(url: String): Unit = js("window.location.assign(url)")

private fun jsReplaceState(url: String): Unit = js("window.history.replaceState(null, '', url)")

private fun jsSetHash(hash: String): Unit = js("(function () { window.location.hash = hash; })()")

private fun jsOnHashChange(listener: () -> Unit): Unit =
    js("window.addEventListener('hashchange', function () { listener(); })")

private fun jsHistoryBack(): Unit = js("window.history.back()")

private fun jsSetLeaveWarning(on: Boolean): Unit =
    js("(function () { window.__familyTreeLeaveWarning = on; if (!window.__familyTreeLeaveListener) { window.__familyTreeLeaveListener = true; window.addEventListener('beforeunload', function (e) { if (window.__familyTreeLeaveWarning) { e.preventDefault(); e.returnValue = ''; } }); } })()")

private fun jsAnnounce(text: String): Unit =
    js("(function () { try { var el = document.getElementById('family-tree-announcer'); if (!el) { el = document.createElement('div'); el.id = 'family-tree-announcer'; el.setAttribute('role', 'status'); el.setAttribute('aria-live', 'polite'); el.style.cssText = 'position:absolute;width:1px;height:1px;margin:-1px;padding:0;overflow:hidden;clip:rect(0 0 0 0);white-space:nowrap;border:0;'; document.body.appendChild(el); } el.textContent = ''; window.setTimeout(function () { el.textContent = text; }, 50); } catch (e) { } })()")

private fun jsSessionWorks(): Boolean =
    js("(function () { try { var k = '__family_tree_probe__'; window.sessionStorage.setItem(k, '1'); window.sessionStorage.removeItem(k); return true; } catch (e) { return false; } })()")

private fun jsSessionGet(key: String): String? =
    js("(function () { try { return window.sessionStorage.getItem(key); } catch (e) { return null; } })()")

private fun jsSessionSet(key: String, value: String): Boolean =
    js("(function () { try { window.sessionStorage.setItem(key, value); return true; } catch (e) { return false; } })()")

private fun jsLocalGet(key: String): String? =
    js("(function () { try { return window.localStorage.getItem(key); } catch (e) { return null; } })()")

private fun jsLocalSet(key: String, value: String): Unit =
    js("(function () { try { window.localStorage.setItem(key, value); } catch (e) { } })()")

private fun jsSessionRemove(key: String): Unit =
    js("(function () { try { window.sessionStorage.removeItem(key); } catch (e) { } })()")

private fun jsRandomHex(count: Int): String =
    js("(function () { try { return Array.prototype.map.call(window.crypto.getRandomValues(new Uint8Array(count)), function (b) { return ('0' + b.toString(16)).slice(-2); }).join(''); } catch (e) { return ''; } })()")

private fun jsSha256Hex(text: String, onDone: (String) -> Unit, onError: (String) -> Unit): Unit =
    js("(function () { try { window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(text)).then(function (buffer) { onDone(Array.prototype.map.call(new Uint8Array(buffer), function (b) { return ('0' + b.toString(16)).slice(-2); }).join('')); }, function () { onError('digest'); }); } catch (e) { onError('digest'); } })()")

private fun jsPickFile(accept: String, maxBytes: Double, onDone: (String, Double, Boolean, String) -> Unit): Unit =
    js("(function () { try { var input = document.createElement('input'); input.type = 'file'; input.accept = accept; input.style.display = 'none'; input.addEventListener('change', function () { var file = input.files && input.files[0]; if (input.parentNode) { input.parentNode.removeChild(input); } if (!file) { return; } var type = file.type || ''; var size = file.size; if (size > maxBytes || accept.split(',').indexOf(type) < 0) { onDone(type, size, false, ''); return; } var reader = new FileReader(); reader.onload = function () { var url = String(reader.result); var comma = url.indexOf(','); if (comma >= 0) { onDone(type, size, true, url.substring(comma + 1)); } }; reader.readAsDataURL(file); }); document.body.appendChild(input); input.click(); } catch (e) { } })()")

internal actual fun pickFileBase64(accept: String, maxBytes: Double, onDone: (String, Double, Boolean, String) -> Unit) =
    jsPickFile(accept, maxBytes, onDone)

private fun jsSendKeysToCanvas(): Unit = js(
    """(function () {
    if (window.__familyTreeKeys) return;
    window.__familyTreeKeys = true;
    var forward = function (event) {
        if (event.target !== document.body && event.target !== document.documentElement) return;
        var canvas = null;
        var hosts = document.body.querySelectorAll('*');
        for (var i = 0; i < hosts.length && !canvas; i++) {
            if (hosts[i].shadowRoot) canvas = hosts[i].shadowRoot.querySelector('canvas');
        }
        if (!canvas) return;
        canvas.focus({ preventScroll: true });
        if (!canvas.dispatchEvent(new KeyboardEvent(event.type, event))) event.preventDefault();
    };
    window.addEventListener('keydown', forward);
    window.addEventListener('keyup', forward);
})()"""
)

internal actual fun windowOrigin(): String = jsOrigin()
internal actual fun windowHref(): String = jsHref()
internal actual fun windowAssign(url: String) = jsAssign(url)
internal actual fun windowReplaceState(url: String) = jsReplaceState(url)
internal actual fun windowSetHash(hash: String) = jsSetHash(hash)
internal actual fun windowOnHashChange(listener: () -> Unit) = jsOnHashChange(listener)
internal actual fun windowHistoryBack() = jsHistoryBack()
internal actual fun windowSetLeaveWarning(on: Boolean) = jsSetLeaveWarning(on)
internal actual fun windowAnnounce(text: String) = jsAnnounce(text)
internal actual fun windowSendKeysToCanvas() = jsSendKeysToCanvas()
internal actual fun sessionStorageWorks(): Boolean = jsSessionWorks()
internal actual fun sessionStorageGet(key: String): String? = jsSessionGet(key)
internal actual fun sessionStorageSet(key: String, value: String): Boolean = jsSessionSet(key, value)
internal actual fun sessionStorageRemove(key: String) = jsSessionRemove(key)
internal actual fun localStorageGet(key: String): String? = jsLocalGet(key)
internal actual fun localStorageSet(key: String, value: String) = jsLocalSet(key, value)
internal actual fun cryptoRandomHex(count: Int): String = jsRandomHex(count)
internal actual fun cryptoSha256Hex(text: String, onDone: (String) -> Unit, onError: (String) -> Unit) =
    jsSha256Hex(text, onDone, onError)
