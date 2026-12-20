if (!Array.prototype.at) Object.defineProperty(Array.prototype, 'at', {
  value: function(i) { return this[i < 0 ? this.length+i : i]; }
});
if (!Object.hasOwn) Object.hasOwn = (obj, key) => Object.prototype.hasOwnProperty.call(obj, key);
