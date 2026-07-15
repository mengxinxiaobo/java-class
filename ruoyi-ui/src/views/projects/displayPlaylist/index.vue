<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="清单名称" prop="playlistName"><query-autocomplete v-model="queryParams.playlistName" :fetcher="listDisplayPlaylist" query-field="playlistName" label-field="playlistName" placeholder="请输入清单名称" @enter="handleQuery" /></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['projects:displayPlaylist:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:displayPlaylist:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:displayPlaylist:remove']">删除</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="playlistList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="编号" prop="playlistId" width="80" align="center" />
      <el-table-column label="清单名称" prop="playlistName" min-width="180" />
      <el-table-column label="状态" width="90" align="center"><template slot-scope="scope"><el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="mini">{{ scope.row.status === '0' ? '启用' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="创建时间" prop="createTime" width="160" align="center" />
      <el-table-column label="操作" width="150" align="center"><template slot-scope="scope"><el-button type="text" icon="el-icon-edit" size="mini" @click="handleUpdate(scope.row)">修改</el-button><el-button type="text" icon="el-icon-delete" size="mini" @click="handleDelete(scope.row)">删除</el-button></template></el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="860px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="清单名称" prop="playlistName"><el-input v-model="form.playlistName" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio label="0">启用</el-radio><el-radio label="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="播放内容">
          <el-button type="primary" size="mini" icon="el-icon-plus" @click="addItem">添加媒体</el-button>
          <el-table :data="form.items" style="margin-top: 10px">
            <el-table-column label="媒体文件" min-width="220">
              <template slot-scope="scope">
                <el-select v-model="scope.row.mediaId" filterable placeholder="请选择媒体" style="width: 100%">
                  <el-option v-for="m in mediaOptions" :key="m.mediaId" :label="m.mediaId + ' - ' + m.mediaName + ' (' + (m.mediaType === 'VIDEO' ? '视频' : '图片') + ')'" :value="m.mediaId" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="排序" width="100"><template slot-scope="scope"><el-input-number v-model="scope.row.sortNo" :min="0" :max="9999" size="mini" /></template></el-table-column>
            <el-table-column label="停留秒数" width="120"><template slot-scope="scope"><el-input-number v-model="scope.row.durationSec" :min="0" :max="3600" size="mini" /></template></el-table-column>
            <el-table-column label="操作" width="90"><template slot-scope="scope"><el-button type="text" icon="el-icon-delete" @click="form.items.splice(scope.$index, 1)">移除</el-button></template></el-table-column>
          </el-table>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="open=false">取消</el-button></div>
    </el-dialog>
  </div>
</template>

<script>
import { listDisplayPlaylist, getDisplayPlaylist, addDisplayPlaylist, updateDisplayPlaylist, delDisplayPlaylist } from '@/api/projects/displayPlaylist'
import { listDisplayMedia } from '@/api/projects/displayMedia'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'DisplayPlaylist',
  components: { QueryAutocomplete },
  data() {
    return { loading: true, ids: [], single: true, multiple: true, showSearch: true, total: 0, playlistList: [], mediaOptions: [], open: false, title: '', form: {}, queryParams: { pageNum: 1, pageSize: 10, playlistName: null }, rules: { playlistName: [{ required: true, message: '清单名称不能为空', trigger: 'blur' }] } }
  },
  created() { this.refreshPage() },
  activated() { this.refreshPage() },
  methods: {
    listDisplayPlaylist,
    refreshPage() {
      this.getList()
      this.loadMedia()
    },
    getList() { this.loading = true; listDisplayPlaylist(this.queryParams).then(r => { this.playlistList = r.rows || []; this.total = r.total; this.loading = false }) },
    loadMedia() { listDisplayMedia({ pageNum: 1, pageSize: 1000, status: '0' }).then(r => { this.mediaOptions = r.rows || [] }) },
    reset() { this.form = { playlistId: null, playlistName: null, status: '0', items: [] }; this.resetForm('form') },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm('queryForm'); this.handleQuery() },
    handleSelectionChange(s) { this.ids = s.map(i => i.playlistId); this.single = s.length !== 1; this.multiple = !s.length },
    handleAdd() { this.reset(); this.open = true; this.title = '新增展示清单' },
    handleUpdate(row) { this.reset(); const id = row.playlistId || this.ids[0]; getDisplayPlaylist(id).then(r => { this.form = r.data || {}; this.form.items = this.form.items || []; this.open = true; this.title = '修改展示清单' }) },
    addItem() { this.form.items.push({ mediaId: null, sortNo: this.form.items.length, durationSec: 10 }) },
    submitForm() { this.$refs.form.validate(v => { if (!v) return; const req = this.form.playlistId ? updateDisplayPlaylist(this.form) : addDisplayPlaylist(this.form); req.then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() }) }) },
    handleDelete(row) { const ids = row.playlistId || this.ids; this.$modal.confirm('确认删除展示清单编号为 "' + ids + '" 的数据项？').then(() => delDisplayPlaylist(ids)).then(() => { this.$modal.msgSuccess('删除成功'); this.getList() }).catch(() => {}) }
  }
}
</script>
