<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="true" label-width="80px">
      <el-form-item label="教室名称" prop="roomName">
        <query-autocomplete
          v-model="queryParams.roomName"
          :fetcher="listRoom"
          query-field="roomName"
          label-field="roomName"
          :extra-fields="['roomCode', 'department']"
          placeholder="请输入教室名称"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="教室编号" prop="roomCode">
        <query-autocomplete
          v-model="queryParams.roomCode"
          :fetcher="listRoom"
          query-field="roomCode"
          label-field="roomCode"
          :extra-fields="['roomName', 'department']"
          placeholder="请输入教室编号"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="所属部门" prop="department">
        <query-autocomplete
          v-model="queryParams.department"
          :fetcher="listRoom"
          query-field="department"
          label-field="department"
          :extra-fields="['roomName', 'roomCode']"
          placeholder="请输入所属部门"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 120px">
          <el-option label="正常" value="1" />
          <el-option label="停用" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['projects:room:add']"
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['projects:room:edit']"
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['projects:room:remove']"
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['projects:room:export']"
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
        >导出</el-button>
      </el-col>
      <right-toolbar :show-search.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="roomList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="教室ID" align="center" prop="roomId" width="100" />
      <el-table-column label="教室名称" align="center" prop="roomName" min-width="140" show-overflow-tooltip />
      <el-table-column label="教室编号" align="center" prop="roomCode" width="110" />
      <el-table-column label="教室类型" align="center" prop="roomType" width="100" />
      <el-table-column label="所属部门" align="center" prop="department" min-width="120" show-overflow-tooltip />
      <el-table-column label="容量" align="center" prop="capacity" width="90" />
      <el-table-column label="座位图" align="center" min-width="150" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.seatLayoutName || formatSeatLayoutType(scope.row.seatLayoutType) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="座位排列" align="center" width="110">
        <template slot-scope="scope">
          <span v-if="scope.row.seatLayoutType !== 'NONE'">{{ scope.row.seatRows || 0 }}排{{ scope.row.seatColumns || 0 }}列</span>
          <span v-else>无座位</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="90">
        <template slot-scope="scope">
          <el-tag :type="String(scope.row.status) === '1' ? 'success' : 'info'">
            {{ String(scope.row.status) === '1' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" align="center" prop="remark" min-width="120" show-overflow-tooltip />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="160">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['projects:room:edit']"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
          >修改</el-button>
          <el-button
            v-hasPermi="['projects:room:remove']"
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" :visible.sync="open" width="620px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教室名称" prop="roomName">
          <el-input v-model="form.roomName" placeholder="请输入教室名称" />
        </el-form-item>
        <el-form-item label="教室编号" prop="roomCode">
          <el-input v-model="form.roomCode" placeholder="请输入教室编号" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="教室类型" prop="roomType">
              <el-input v-model="form.roomType" placeholder="请输入教室类型" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="容量" prop="capacity">
              <el-input-number v-model="form.capacity" :min="0" :max="9999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="所属部门" prop="department">
          <el-input v-model="form.department" placeholder="请输入所属部门" />
        </el-form-item>
        <el-form-item label="座位图类型" prop="seatLayoutType">
          <el-select v-model="form.seatLayoutType" placeholder="请选择座位图类型" style="width: 100%" @change="handleSeatLayoutTypeChange">
            <el-option label="标准座位图（6排8列）" value="STANDARD" />
            <el-option label="综合楼座位图（20排15列）" value="LARGE" />
            <el-option label="无座位信息" value="NONE" />
            <el-option label="自定义座位图" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item label="座位图名称" prop="seatLayoutName">
          <el-input v-model="form.seatLayoutName" placeholder="请输入座位图名称" />
        </el-form-item>
        <el-form-item v-if="form.seatLayoutType !== 'NONE'" label="座位排列" prop="seatRows">
          <el-row :gutter="8">
            <el-col :span="10">
              <el-input-number v-model="form.seatRows" :min="1" :max="40" controls-position="right" style="width: 100%" />
            </el-col>
            <el-col :span="2" style="text-align:center; line-height:32px;">排</el-col>
            <el-col :span="10">
              <el-input-number v-model="form.seatColumns" :min="1" :max="40" controls-position="right" style="width: 100%" />
            </el-col>
            <el-col :span="2" style="line-height:32px;">列</el-col>
          </el-row>
        </el-form-item>
        <el-form-item v-if="form.seatLayoutType !== 'NONE'" label="列间隔" prop="seatGroupGapAfter">
          <el-input v-model="form.seatGroupGapAfter" placeholder="如：3,6,9,12，表示这些列后增加间隔" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio label="1">正常</el-radio>
            <el-radio label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listRoom, getRoom, delRoom, addRoom, updateRoom } from '@/api/projects/room'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'Room',
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      roomList: [],
      title: '',
      open: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        roomName: null,
        roomCode: null,
        roomType: null,
        department: null,
        capacity: null,
        seatLayoutType: null,
        seatLayoutName: null,
        seatRows: null,
        seatColumns: null,
        seatGroupGapAfter: null,
        status: '1'
      },
      form: {},
      rules: {
        roomName: [
          { required: true, message: '教室名称不能为空', trigger: 'blur' }
        ],
        status: [
          { required: true, message: '状态不能为空', trigger: 'change' }
        ],
        seatLayoutType: [
          { required: true, message: '座位图类型不能为空', trigger: 'change' }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  activated() {
    this.getList()
  },
  methods: {
    listRoom,
    getList() {
      this.loading = true
      listRoom(this.queryParams).then(response => {
        this.roomList = response.rows || []
        this.total = response.total || 0
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        roomId: null,
        roomName: null,
        roomCode: null,
        roomType: null,
        department: null,
        capacity: null,
        seatLayoutType: 'STANDARD',
        seatLayoutName: '标准座位图',
        seatRows: 6,
        seatColumns: 8,
        seatGroupGapAfter: null,
        status: '1',
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null,
        remark: null
      }
      this.resetForm('form')
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParams.status = '1'
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.roomId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.handleSeatLayoutTypeChange(this.form.seatLayoutType)
      this.open = true
      this.title = '添加教室'
    },
    handleUpdate(row) {
      this.reset()
      const roomId = row.roomId || this.ids
      getRoom(roomId).then(response => {
        this.form = response.data || {}
        if (!this.form.seatLayoutType) {
          this.form.seatLayoutType = 'STANDARD'
        }
        if (this.form.status == null) {
          this.form.status = '1'
        }
        this.handleSeatLayoutTypeChange(this.form.seatLayoutType, false)
        this.open = true
        this.title = '修改教室'
      })
    },
    handleSeatLayoutTypeChange(value, overwrite = true) {
      if (value === 'LARGE') {
        if (overwrite || !this.form.seatRows) this.form.seatRows = 20
        if (overwrite || !this.form.seatColumns) this.form.seatColumns = 15
        if (overwrite || !this.form.seatLayoutName) this.form.seatLayoutName = '综合楼座位图'
        if (overwrite || !this.form.seatGroupGapAfter) this.form.seatGroupGapAfter = '3,6,9,12'
      } else if (value === 'NONE') {
        this.form.seatRows = 0
        this.form.seatColumns = 0
        this.form.seatLayoutName = '无座位信息'
        this.form.seatGroupGapAfter = null
      } else if (value === 'STANDARD') {
        if (overwrite || !this.form.seatRows) this.form.seatRows = 6
        if (overwrite || !this.form.seatColumns) this.form.seatColumns = 8
        if (overwrite || !this.form.seatLayoutName) this.form.seatLayoutName = '标准座位图'
        if (overwrite) this.form.seatGroupGapAfter = null
      }
    },
    formatSeatLayoutType(value) {
      if (value === 'LARGE') return '综合楼座位图'
      if (value === 'NONE') return '无座位信息'
      if (value === 'CUSTOM') return '自定义座位图'
      return '标准座位图'
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const request = this.form.roomId != null ? updateRoom(this.form) : addRoom(this.form)
        request.then(response => {
          const pushedCount = response && response.pushedCount
          const suffix = pushedCount != null ? `，已同步终端数：${pushedCount}` : ''
          this.$modal.msgSuccess((this.form.roomId != null ? '修改成功' : '新增成功') + suffix)
          this.open = false
          this.getList()
        })
      })
    },
    handleDelete(row) {
      const roomIds = row.roomId || this.ids
      this.$modal.confirm('是否确认删除教室编号为"' + roomIds + '"的数据项？').then(() => {
        return delRoom(roomIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    handleExport() {
      this.download('projects/room/export', {
        ...this.queryParams
      }, `room_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
