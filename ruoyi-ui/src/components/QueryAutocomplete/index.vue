<template>
  <el-autocomplete
    class="query-autocomplete"
    :value="value"
    :fetch-suggestions="querySearch"
    :placeholder="placeholder"
    :clearable="clearable"
    :debounce="debounce"
    :trigger-on-focus="false"
    :value-key="valueKey"
    popper-class="query-autocomplete-popper"
    @input="$emit('input', $event)"
    @select="handleSelect"
    @keyup.enter.native="$emit('enter')"
  >
    <template slot-scope="{ item }">
      <div class="query-autocomplete-title">{{ item[valueKey] }}</div>
      <div v-if="item.subText" class="query-autocomplete-sub">{{ item.subText }}</div>
    </template>
  </el-autocomplete>
</template>

<script>
export default {
  name: "QueryAutocomplete",
  props: {
    value: {
      type: [String, Number],
      default: null
    },
    placeholder: {
      type: String,
      default: "请输入关键字"
    },
    fetcher: {
      type: Function,
      required: true
    },
    queryField: {
      type: String,
      required: true
    },
    labelField: {
      type: String,
      required: true
    },
    valueField: {
      type: String,
      default: ""
    },
    extraFields: {
      type: Array,
      default: () => []
    },
    pageSize: {
      type: Number,
      default: 100
    },
    fixedQuery: {
      type: Object,
      default: () => ({})
    },
    debounce: {
      type: Number,
      default: 250
    },
    clearable: {
      type: Boolean,
      default: true
    },
    valueKey: {
      type: String,
      default: "value"
    }
  },
  methods: {
    querySearch(keyword, callback) {
      const text = String(keyword || "").trim()
      if (!text) {
        callback([])
        return
      }
      const query = {
        ...this.fixedQuery,
        pageNum: 1,
        pageSize: this.pageSize,
        [this.queryField]: text
      }
      this.fetcher(query).then(response => {
        const rows = response.rows || response.data || []
        const seen = new Set()
        const suggestions = rows
          .map(row => this.toSuggestion(row))
          .filter(item => {
            if (!item.value || seen.has(item.value)) {
              return false
            }
            seen.add(item.value)
            return true
          })
        callback(suggestions)
      }).catch(() => callback([]))
    },
    toSuggestion(row) {
      const value = row[this.valueField || this.labelField]
      const label = row[this.labelField] || value
      const subText = this.extraFields
        .map(field => row[field])
        .filter(item => item != null && item !== "")
        .join(" / ")
      return {
        value: label,
        rawValue: value,
        subText,
        row
      }
    },
    handleSelect(item) {
      this.$emit("input", item.rawValue)
      this.$emit("select", item.row)
      this.$emit("enter")
    }
  }
}
</script>

<style scoped>
.query-autocomplete {
  width: 100%;
}

.query-autocomplete-title {
  line-height: 20px;
}

.query-autocomplete-sub {
  color: #909399;
  font-size: 12px;
  line-height: 18px;
}
</style>

<style>
.query-autocomplete-popper .el-autocomplete-suggestion__wrap {
  max-height: 360px;
  overflow-y: auto;
}

.query-autocomplete-popper li {
  line-height: 20px;
  padding-top: 8px;
  padding-bottom: 8px;
}
</style>
