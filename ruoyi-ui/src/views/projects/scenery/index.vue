<template>
  <div class="app-container">
    <el-form ref="queryForm" :model="queryParams" size="small" v-show="showSearch" :inline="true" label-width="80px">
      <el-form-item label="图片标题" prop="mediaTitle">
        <query-autocomplete v-model="queryParams.mediaTitle" :fetcher="listScreenMedia" :fixed-query="{ mediaType: 'SCENERY' }" query-field="mediaTitle" label-field="mediaTitle" placeholder="请输入图片标题" @enter="handleQuery" />
      </el-form-item>
      <el-form-item label="推送范围" prop="targetType">
        <el-select v-model="queryParams.targetType" placeholder="请选择推送范围" clearable style="width: 150px">
          <el-option label="全局" value="1" />
          <el-option label="指定设备" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 120px">
          <el-option label="启用" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button v-hasPermi="['projects:screenMedia:add']" type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button v-hasPermi="['projects:screenMedia:edit']" type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button v-hasPermi="['projects:screenMedia:remove']" type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button v-hasPermi="['projects:screenMedia:push']" type="primary" plain icon="el-icon-position" size="mini" @click="handlePush()">发布到终端</el-button>
      </el-col>
      <right-toolbar :show-search.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="displayMediaList" row-key="virtualId" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="mediaId" width="80" />
      <el-table-column label="序号" align="center" prop="displayIndex" width="70" />
      <el-table-column label="标题" align="center" prop="mediaTitle" show-overflow-tooltip min-width="150" />
      <el-table-column label="图片" align="center" width="130">
        <template slot-scope="scope">
          <el-image
            v-if="scope.row.mediaUrl"
            :src="resolveMediaUrl(scope.row.mediaUrl)"
            :preview-src-list="previewImageList"
            style="width: 80px; height: 50px; border-radius: 4px;"
            fit="cover"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="推送范围" align="center" width="100">
        <template slot-scope="scope">{{ scope.row.targetType === '2' ? '指定设备' : '全局' }}</template>
      </el-table-column>
      <el-table-column label="设备ID" align="center" prop="targetTerminalId" width="90" />
      <el-table-column label="排序" align="center" prop="sortNo" width="80" />
      <el-table-column label="状态" align="center" width="80">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="mini">{{ scope.row.status === '0' ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
        <template slot-scope="scope">
          <el-button v-hasPermi="['projects:screenMedia:push']" size="mini" type="text" icon="el-icon-position" @click="handlePush(scope.row)">发布</el-button>
          <el-button v-hasPermi="['projects:screenMedia:edit']" size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button v-hasPermi="['projects:screenMedia:remove']" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="680px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="图片标题" prop="mediaTitle">
          <el-input v-model="form.mediaTitle" placeholder="请输入图片标题" />
        </el-form-item>
        <el-form-item :label="form.mediaId ? '风光图片' : '风光图片'" prop="mediaUrl">
          <image-upload v-model="form.mediaUrl" :limit="form.mediaId ? 1 : 20" />
        </el-form-item>
        <el-alert
          v-if="!form.mediaId"
          title="新增时可以一次上传多张图片，保存后会自动拆成多条图片记录，管理员界面中逐张显示。"
          type="info"
          :closable="false"
          show-icon
          style="margin: -8px 0 16px 100px; width: calc(100% - 100px);"
        />
        <el-row>
          <el-col :span="12">
            <el-form-item label="推送范围" prop="targetType">
              <el-radio-group v-model="form.targetType" @change="handleTargetTypeChange">
                <el-radio label="1">全局</el-radio>
                <el-radio label="2">指定设备</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.targetType === '2'" :span="12">
            <el-form-item label="指定设备" prop="targetTerminalId">
              <el-select v-model="form.targetTerminalId" filterable placeholder="请选择设备" style="width: 100%">
                <el-option v-for="item in terminalOptions" :key="item.terminalId" :label="item.terminalId + ' - ' + (item.deviceName || '未命名')" :value="item.terminalId" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="排序" prop="sortNo">
              <el-input-number v-model="form.sortNo" :min="0" :max="9999" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">启用</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="cancel">取消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listScreenMedia, getScreenMedia, delScreenMedia, addScreenMedia, updateScreenMedia, pushScreenMedia } from '@/api/projects/screenMedia'
import { listTerminal } from '@/api/projects/terminal'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'ProjectsScenery',
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true,
      ids: [],
      selectedRows: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      mediaList: [],
      terminalOptions: [],
      title: '',
      open: false,
      queryParams: { pageNum: 1, pageSize: 10, mediaType: 'SCENERY', mediaTitle: null, targetType: null, status: null },
      form: {},
      rules: {
        mediaTitle: [{ required: true, message: '图片标题不能为空', trigger: 'blur' }],
        mediaUrl: [{ required: true, message: '请上传风光图片', trigger: 'change' }],
        targetType: [{ required: true, message: '推送范围不能为空', trigger: 'change' }],
        targetTerminalId: [{ required: true, message: '指定设备不能为空', trigger: 'change' }]
      }
    }
  },
  computed: {
    displayMediaList() {
      const result = []
      this.mediaList.forEach(row => {
        const urls = this.splitMediaUrls(row.mediaUrl)
        if (!urls.length) {
          result.push({ ...row, virtualId: `${row.mediaId}-0`, displayIndex: result.length + 1, imageIndex: 0, rowImageCount: 0, allImageUrls: [] })
          return
        }
        urls.forEach((url, index) => {
          result.push({
            ...row,
            mediaUrl: url,
            virtualId: `${row.mediaId}-${index}`,
            displayIndex: result.length + 1,
            imageIndex: index,
            rowImageCount: urls.length,
            allImageUrls: urls
          })
        })
      })
      return result
    },
    previewImageList() {
      return this.displayMediaList.map(item => this.resolveMediaUrl(item.mediaUrl)).filter(Boolean)
    }
  },
  created() {
    this.refreshPage()
  },
  activated() {
    this.refreshPage()
  },
  methods: {
    listScreenMedia,
    refreshPage() {
      this.getList()
      this.loadTerminalOptions()
    },
    getList() {
      this.loading = true
      listScreenMedia(this.queryParams).then(response => {
        this.mediaList = response.rows || []
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    loadTerminalOptions() {
      listTerminal({ pageNum: 1, pageSize: 1000 }).then(response => {
        this.terminalOptions = response.rows || []
      })
    },
    splitMediaUrls(value) {
      if (!value) return []
      if (Array.isArray(value)) return value.map(item => String(item || '').trim()).filter(Boolean)
      return String(value).split(',').map(item => item.trim()).filter(Boolean)
    },
    resolveMediaUrl(url) {
      const value = (url || '').trim()
      if (!value || value.startsWith('http://') || value.startsWith('https://') || value.startsWith('data:') || value.startsWith('blob:')) {
        return value
      }
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      if (baseUrl && value.startsWith(baseUrl)) {
        return value
      }
      return baseUrl + (value.startsWith('/') ? value : '/' + value)
    },
    reset() {
      this.form = {
        mediaId: null,
        mediaType: 'SCENERY',
        mediaTitle: null,
        mediaUrl: null,
        targetType: '1',
        targetTerminalId: null,
        sortNo: 1,
        status: '0',
        remark: null,
        imageIndex: null,
        allImageUrls: []
      }
      this.resetForm('form')
    },
    cancel() {
      this.open = false
      this.reset()
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParams.mediaType = 'SCENERY'
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.selectedRows = selection
      this.ids = selection.map(item => item.virtualId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '新增校园风光图片'
    },
    handleUpdate(row) {
      this.reset()
      const target = row || this.selectedRows[0]
      const mediaId = target.mediaId
      getScreenMedia(mediaId).then(response => {
        const data = response.data || {}
        const urls = this.splitMediaUrls(data.mediaUrl)
        this.form = {
          ...data,
          mediaType: 'SCENERY',
          mediaUrl: target.mediaUrl || urls[0] || data.mediaUrl,
          targetType: data.targetType || '1',
          status: data.status || '0',
          imageIndex: target.imageIndex || 0,
          allImageUrls: urls
        }
        this.open = true
        this.title = '修改校园风光图片'
      })
    },
    handleTargetTypeChange(val) {
      if (val !== '2') {
        this.form.targetTerminalId = null
      }
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.form.mediaType = 'SCENERY'
        if (this.form.targetType !== '2') this.form.targetTerminalId = null
        if (this.form.mediaId != null) {
          this.updateOneImage()
        } else {
          this.addImages()
        }
      })
    },
    addImages() {
      const urls = this.splitMediaUrls(this.form.mediaUrl)
      const baseSortNo = Number(this.form.sortNo || 0)
      const requests = urls.map((url, index) => {
        return addScreenMedia({
          ...this.form,
          mediaId: null,
          mediaUrl: url,
          sortNo: baseSortNo + index
        })
      })
      Promise.all(requests).then(() => {
        this.$modal.msgSuccess(`新增成功，共添加 ${urls.length} 张图片`)
        this.open = false
        this.getList()
      })
    },
    updateOneImage() {
      const nextUrls = this.splitMediaUrls(this.form.allImageUrls)
      const newUrl = this.splitMediaUrls(this.form.mediaUrl)[0] || ''
      const payload = this.toMediaPayload(this.form)
      if (nextUrls.length > 1) {
        nextUrls.splice(this.form.imageIndex || 0, 1, newUrl)
        payload.mediaUrl = nextUrls.join(',')
      } else {
        payload.mediaUrl = newUrl
      }
      updateScreenMedia(payload).then(() => {
        this.$modal.msgSuccess('修改成功')
        this.open = false
        this.getList()
      })
    },
    handleDelete(row) {
      const rows = row ? [row] : this.selectedRows
      if (!rows.length) return
      const names = rows.map(item => item.mediaTitle || item.mediaId).join('、')
      this.$modal.confirm('是否确认删除校园风光图片“' + names + '”？删除后会同步到在线安卓端。').then(() => {
        return this.deleteImageRows(rows)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    deleteImageRows(rows) {
      const groups = {}
      rows.forEach(row => {
        if (!groups[row.mediaId]) {
          groups[row.mediaId] = { source: row, indexes: [] }
        }
        groups[row.mediaId].indexes.push(row.imageIndex || 0)
      })
      const requests = Object.keys(groups).map(mediaId => {
        const group = groups[mediaId]
        const source = group.source
        const indexes = Array.from(new Set(group.indexes))
        const urls = source.allImageUrls && source.allImageUrls.length ? source.allImageUrls.slice() : this.splitMediaUrls(source.mediaUrl)
        if (urls.length <= 1 || indexes.length >= urls.length) {
          return delScreenMedia(mediaId)
        }
        const remaining = urls.filter((_, index) => !indexes.includes(index))
        return updateScreenMedia(this.toMediaPayload({
          ...source,
          mediaUrl: remaining.join(','),
          mediaType: 'SCENERY'
        }))
      })
      return Promise.all(requests).then(() => pushScreenMedia({ mediaType: 'SCENERY' }).catch(() => {}))
    },
    toMediaPayload(source) {
      return {
        mediaId: source.mediaId,
        mediaType: 'SCENERY',
        mediaTitle: source.mediaTitle,
        mediaUrl: source.mediaUrl,
        targetType: source.targetType,
        targetTerminalId: source.targetType === '2' ? source.targetTerminalId : null,
        sortNo: source.sortNo,
        status: source.status,
        remark: source.remark
      }
    },
    handlePush(row) {
      const params = { mediaType: 'SCENERY' }
      if (row && row.targetType === '2') params.targetTerminalId = row.targetTerminalId
      this.$modal.confirm('确认发布校园风光图片到终端吗？').then(() => {
        return pushScreenMedia(params)
      }).then(response => {
        const data = response.data || {}
        this.$modal.msgSuccess(`发布成功，设备数：${data.pushedCount || 0}`)
      }).catch(() => {})
    }
  }
}
</script>
