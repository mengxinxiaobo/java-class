<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="图片标题" prop="mediaTitle">
        <query-autocomplete v-model="queryParams.mediaTitle" :fetcher="listScreenMedia" :fixed-query="{ mediaType: 'NAVIGATION' }" query-field="mediaTitle" label-field="mediaTitle" placeholder="请输入图片标题" @enter="handleQuery" />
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
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['projects:screenMedia:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:screenMedia:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:screenMedia:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-position" size="mini" @click="handlePush()" v-hasPermi="['projects:screenMedia:push']">发布到终端</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="mediaList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="mediaId" width="80" />
      <el-table-column label="标题" align="center" prop="mediaTitle" show-overflow-tooltip min-width="150" />
      <el-table-column label="图片" align="center" width="120">
        <template slot-scope="scope">
          <el-image v-if="scope.row.mediaUrl" :src="resolveMediaUrl(scope.row.mediaUrl)" :preview-src-list="[resolveMediaUrl(scope.row.mediaUrl)]" style="width: 72px; height: 46px; border-radius: 4px;" fit="cover" />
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
          <el-button size="mini" type="text" icon="el-icon-position" @click="handlePush(scope.row)" v-hasPermi="['projects:screenMedia:push']">发布</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['projects:screenMedia:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['projects:screenMedia:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="640px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="图片标题" prop="mediaTitle">
          <el-input v-model="form.mediaTitle" placeholder="请输入图片标题" />
        </el-form-item>
        <el-form-item label="导航图片" prop="mediaUrl">
          <image-upload v-model="form.mediaUrl" :limit="1" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="推送范围" prop="targetType">
              <el-radio-group v-model="form.targetType" @change="handleTargetTypeChange">
                <el-radio label="1">全局</el-radio>
                <el-radio label="2">指定设备</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.targetType === '2'">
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
  name: 'ProjectsNavigation',
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      mediaList: [],
      terminalOptions: [],
      title: '',
      open: false,
      queryParams: { pageNum: 1, pageSize: 10, mediaType: 'NAVIGATION', mediaTitle: null, targetType: null, status: null },
      form: {},
      rules: {
        mediaTitle: [{ required: true, message: '图片标题不能为空', trigger: 'blur' }],
        mediaUrl: [{ required: true, message: '请上传导航图片', trigger: 'change' }],
        targetType: [{ required: true, message: '推送范围不能为空', trigger: 'change' }],
        targetTerminalId: [{ required: true, message: '指定设备不能为空', trigger: 'change' }]
      }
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
      })
    },
    loadTerminalOptions() {
      listTerminal({ pageNum: 1, pageSize: 1000 }).then(response => {
        this.terminalOptions = response.rows || []
      })
    },
    reset() {
      this.form = { mediaId: null, mediaType: 'NAVIGATION', mediaTitle: null, mediaUrl: null, targetType: '1', targetTerminalId: null, sortNo: 1, status: '0', remark: null }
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
      this.queryParams.mediaType = 'NAVIGATION'
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.mediaId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '新增导航指引图片'
    },
    handleUpdate(row) {
      this.reset()
      const mediaId = row.mediaId || this.ids[0]
      getScreenMedia(mediaId).then(response => {
        this.form = response.data
        this.form.mediaType = 'NAVIGATION'
        this.form.targetType = this.form.targetType || '1'
        this.form.status = this.form.status || '0'
        this.open = true
        this.title = '修改导航指引图片'
      })
    },
    handleTargetTypeChange(val) {
      if (val !== '2') {
        this.form.targetTerminalId = null
      }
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
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.form.mediaType = 'NAVIGATION'
        if (this.form.targetType !== '2') this.form.targetTerminalId = null
        const request = this.form.mediaId != null ? updateScreenMedia(this.form) : addScreenMedia(this.form)
        request.then(() => {
          this.$modal.msgSuccess(this.form.mediaId != null ? '修改成功' : '新增成功')
          this.open = false
          this.getList()
        })
      })
    },
    handleDelete(row) {
      const mediaIds = row.mediaId || this.ids
      this.$modal.confirm('是否确认删除导航指引图片编号为"' + mediaIds + '"的数据项？删除后会同步到在线安卓端。').then(() => {
        return delScreenMedia(mediaIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    handlePush(row) {
      const params = { mediaType: 'NAVIGATION' }
      if (row && row.targetType === '2') params.targetTerminalId = row.targetTerminalId
      this.$modal.confirm('确认发布导航指引图片到终端吗？').then(() => {
        return pushScreenMedia(params)
      }).then(response => {
        const data = response.data || {}
        this.$modal.msgSuccess(`发布成功，设备数：${data.pushedCount || 0}`)
      }).catch(() => {})
    }
  }
}
</script>
